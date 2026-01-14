package com.example.application.order.ui;

import com.example.application.order.application.OrderService;
import com.example.application.order.domain.Order;
import com.example.application.order.domain.OrderStatus;
import com.example.application.order.infrastructure.OrderBroadcaster;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.time.format.DateTimeFormatter;

@PageTitle("Orders")
@Route(value = "")
@Menu(order = 0, icon = LineAwesomeIconUrl.LIST_SOLID)
public class OrderListView extends VerticalLayout {

    private final OrderService orderService;
    private final Grid<Order> grid = new Grid<>(Order.class, false);
    private final TextField searchField = new TextField();
    private final ComboBox<OrderStatus> statusFilter = new ComboBox<>();
    private Registration broadcasterRegistration;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public OrderListView(OrderService orderService) {
        this.orderService = orderService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        add(new H2("Orders"));
        add(createToolbar());
        add(createGrid());

        refreshGrid();
    }

    private HorizontalLayout createToolbar() {
        HorizontalLayout toolbar = new HorizontalLayout();
        toolbar.setWidthFull();
        toolbar.setJustifyContentMode(JustifyContentMode.BETWEEN);

        searchField.setPlaceholder("Search orders...");
        searchField.setClearButtonVisible(true);
        searchField.setWidth("300px");
        searchField.addValueChangeListener(e -> refreshGrid());

        statusFilter.setPlaceholder("Filter by status");
        statusFilter.setItems(OrderStatus.values());
        statusFilter.setItemLabelGenerator(OrderStatus::getDisplayName);
        statusFilter.setClearButtonVisible(true);
        statusFilter.setWidth("200px");
        statusFilter.addValueChangeListener(e -> refreshGrid());

        Button refreshButton = new Button("Refresh", e -> refreshGrid());

        Button createButton = new Button("Create Order", e ->
                UI.getCurrent().navigate(OrderCreationView.class));
        createButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout leftSide = new HorizontalLayout(searchField, statusFilter, refreshButton);
        leftSide.setSpacing(true);

        toolbar.add(leftSide, createButton);

        return toolbar;
    }

    private Grid<Order> createGrid() {
        grid.setSizeFull();

        grid.addColumn(order -> order.getId().toString().substring(0, 8) + "...")
                .setHeader("Order ID")
                .setWidth("150px")
                .setFlexGrow(0);

        grid.addColumn(Order::getCustomerName)
                .setHeader("Customer")
                .setAutoWidth(true);

        grid.addColumn(order -> order.getItems().size())
                .setHeader("Items")
                .setWidth("100px")
                .setFlexGrow(0);

        grid.addColumn(order -> "$" + order.calculateTotal().getAmount())
                .setHeader("Total")
                .setWidth("150px")
                .setFlexGrow(0);

        grid.addColumn(new ComponentRenderer<>(order -> {
            com.vaadin.flow.component.html.Span badge = new com.vaadin.flow.component.html.Span(
                    order.getStatus().getDisplayName());
            badge.getElement().getThemeList().add("badge");

            String theme = switch (order.getStatus()) {
                case DRAFT -> "contrast";
                case PLACED -> "primary";
                case CONFIRMED -> "success";
                case SHIPPED -> "success";
                case DELIVERED -> "";
                case CANCELLED -> "error";
            };

            if (!theme.isEmpty()) {
                badge.getElement().getThemeList().add(theme);
            }

            return badge;
        }))
                .setHeader("Status")
                .setWidth("150px")
                .setFlexGrow(0);

        grid.addColumn(order -> order.getCreatedAt().format(DATE_FORMATTER))
                .setHeader("Created")
                .setWidth("180px")
                .setFlexGrow(0);

        grid.addColumn(new ComponentRenderer<>(order -> {
            Button viewButton = new Button("View", e ->
                    UI.getCurrent().navigate(OrderDetailsView.class, order.getId().toString()));
            viewButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
            return viewButton;
        }))
                .setHeader("Actions")
                .setWidth("120px")
                .setFlexGrow(0);

        return grid;
    }

    private void refreshGrid() {
        try {
            if (statusFilter.getValue() != null) {
                grid.setItems(orderService.getOrdersByStatus(statusFilter.getValue()));
            } else if (searchField.getValue() != null && !searchField.getValue().isBlank()) {
                grid.setItems(orderService.searchOrders(searchField.getValue()));
            } else {
                grid.setItems(orderService.getAllOrders());
            }
        } catch (Exception e) {
            Notification.show("Error loading orders: " + e.getMessage(), 5000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);

        UI ui = attachEvent.getUI();

        broadcasterRegistration = OrderBroadcaster.register(message -> {
            ui.access(() -> {
                Notification notification = Notification.show(
                        message.message(),
                        3000,
                        Notification.Position.BOTTOM_END
                );

                switch (message.updateType()) {
                    case CREATED -> notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                    case UPDATED -> notification.addThemeVariants(NotificationVariant.LUMO_PRIMARY);
                    case STATUS_CHANGED -> notification.addThemeVariants(NotificationVariant.LUMO_CONTRAST);
                    case DELETED -> notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
                }

                refreshGrid();
            });
        });
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        if (broadcasterRegistration != null) {
            broadcasterRegistration.remove();
        }
        super.onDetach(detachEvent);
    }
}
