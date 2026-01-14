package com.example.application.order.ui;

import com.example.application.order.application.OrderService;
import com.example.application.order.domain.Order;
import com.example.application.order.domain.OrderStatus;
import com.example.application.order.domain.valueobject.OrderItem;
import com.example.application.order.infrastructure.OrderBroadcaster;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@PageTitle("Order Details")
@Route(value = "orders/details")
public class OrderDetailsView extends VerticalLayout implements HasUrlParameter<String> {

    private final OrderService orderService;
    private Order order;
    private UUID orderId;
    private Registration broadcasterRegistration;

    private H2 orderIdLabel;
    private Span statusBadge;
    private Span customerLabel;
    private Span createdAtLabel;
    private Span shippingAddressLabel;
    private TextArea notesField;
    private Grid<OrderItem> itemsGrid;
    private Span subtotalLabel;
    private Span discountLabel;
    private H3 totalLabel;
    private HorizontalLayout actionsLayout;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public OrderDetailsView(OrderService orderService) {
        this.orderService = orderService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);
    }

    @Override
    public void setParameter(BeforeEvent event, String parameter) {
        try {
            this.orderId = UUID.fromString(parameter);
            loadOrder();
            buildUI();
        } catch (IllegalArgumentException e) {
            Notification.show("Invalid order ID", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            UI.getCurrent().navigate(OrderListView.class);
        }
    }

    private void loadOrder() {
        try {
            this.order = orderService.getOrderById(orderId);
        } catch (Exception e) {
            Notification.show("Order not found", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            UI.getCurrent().navigate(OrderListView.class);
        }
    }

    private void buildUI() {
        removeAll();

        add(createHeader());
        add(createInfoSection());
        add(createItemsSection());
        add(createTotalsSection());
        add(createNotesSection());
        add(createActionsSection());
    }

    private HorizontalLayout createHeader() {
        HorizontalLayout header = new HorizontalLayout();
        header.setWidthFull();
        header.setJustifyContentMode(JustifyContentMode.BETWEEN);
        header.setAlignItems(Alignment.CENTER);

        orderIdLabel = new H2("Order: " + order.getId().toString().substring(0, 13) + "...");

        Button backButton = new Button("Back to List", e -> UI.getCurrent().navigate(OrderListView.class));

        header.add(orderIdLabel, backButton);
        return header;
    }

    private VerticalLayout createInfoSection() {
        VerticalLayout section = new VerticalLayout();
        section.setSpacing(true);
        section.setPadding(false);

        statusBadge = new Span(order.getStatus().getDisplayName());
        statusBadge.getElement().getThemeList().add("badge");
        applyStatusTheme(statusBadge, order.getStatus());

        customerLabel = new Span("Customer: " + order.getCustomerName());
        createdAtLabel = new Span("Created: " + order.getCreatedAt().format(DATE_FORMATTER));
        shippingAddressLabel = new Span("Shipping: " + order.getShippingAddress().getFullAddress());

        HorizontalLayout statusLayout = new HorizontalLayout(new Span("Status: "), statusBadge);
        statusLayout.setAlignItems(Alignment.CENTER);

        section.add(statusLayout, customerLabel, createdAtLabel, shippingAddressLabel);
        return section;
    }

    private VerticalLayout createItemsSection() {
        VerticalLayout section = new VerticalLayout();
        section.setSpacing(true);
        section.setPadding(false);

        section.add(new H3("Order Items"));

        itemsGrid = new Grid<>(OrderItem.class, false);
        itemsGrid.setHeight("300px");

        itemsGrid.addColumn(OrderItem::getProductName)
                .setHeader("Product")
                .setAutoWidth(true);

        itemsGrid.addColumn(OrderItem::getQuantity)
                .setHeader("Quantity")
                .setWidth("100px");

        itemsGrid.addColumn(item -> "$" + item.getUnitPrice().getAmount())
                .setHeader("Unit Price")
                .setWidth("150px");

        itemsGrid.addColumn(item -> {
            if (item.getDiscount().getValue().compareTo(java.math.BigDecimal.ZERO) > 0) {
                return item.getDiscount().toString();
            }
            return "No discount";
        })
                .setHeader("Discount")
                .setWidth("150px");

        itemsGrid.addColumn(item -> "$" + item.calculateTotal().getAmount())
                .setHeader("Total")
                .setWidth("150px");

        itemsGrid.setItems(order.getItems());

        section.add(itemsGrid);
        return section;
    }

    private VerticalLayout createTotalsSection() {
        VerticalLayout section = new VerticalLayout();
        section.setSpacing(false);
        section.setPadding(false);
        section.setAlignItems(Alignment.END);

        subtotalLabel = new Span("Subtotal: $" + order.calculateSubtotal().getAmount());
        discountLabel = new Span("Order Discount: -$" + order.getOrderDiscountAmount().getAmount());
        totalLabel = new H3("Total: $" + order.calculateTotal().getAmount());

        section.add(subtotalLabel, discountLabel, totalLabel);
        return section;
    }

    private VerticalLayout createNotesSection() {
        VerticalLayout section = new VerticalLayout();
        section.setSpacing(true);
        section.setPadding(false);

        section.add(new H3("Notes"));

        notesField = new TextArea();
        notesField.setWidthFull();
        notesField.setValue(order.getNotes() != null ? order.getNotes() : "");
        notesField.setMaxLength(2000);

        if (!order.getStatus().isEditable()) {
            notesField.setReadOnly(true);
        }

        Button saveNotesButton = new Button("Save Notes", e -> saveNotes());
        saveNotesButton.setVisible(order.getStatus().isEditable() || order.getStatus() == OrderStatus.CONFIRMED);

        section.add(notesField, saveNotesButton);
        return section;
    }

    private HorizontalLayout createActionsSection() {
        actionsLayout = new HorizontalLayout();
        actionsLayout.setSpacing(true);

        List<OrderStatus> availableTransitions = orderService.getAvailableTransitions(orderId);

        for (OrderStatus targetStatus : availableTransitions) {
            Button transitionButton = createTransitionButton(targetStatus);
            actionsLayout.add(transitionButton);
        }

        if (order.getStatus().isEditable()) {
            Button editButton = new Button("Edit Order", e -> editOrder());
            editButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            actionsLayout.add(editButton);
        }

        return actionsLayout;
    }

    private Button createTransitionButton(OrderStatus targetStatus) {
        Button button = new Button(getTransitionButtonLabel(targetStatus), e -> {
            confirmTransition(targetStatus);
        });

        switch (targetStatus) {
            case PLACED -> button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            case CONFIRMED -> button.addThemeVariants(ButtonVariant.LUMO_SUCCESS);
            case SHIPPED -> button.addThemeVariants(ButtonVariant.LUMO_SUCCESS);
            case DELIVERED -> button.addThemeVariants(ButtonVariant.LUMO_SUCCESS);
            case CANCELLED -> button.addThemeVariants(ButtonVariant.LUMO_ERROR);
        }

        return button;
    }

    private String getTransitionButtonLabel(OrderStatus status) {
        return switch (status) {
            case PLACED -> "Place Order";
            case CONFIRMED -> "Confirm Order";
            case SHIPPED -> "Mark as Shipped";
            case DELIVERED -> "Mark as Delivered";
            case CANCELLED -> "Cancel Order";
            default -> status.getDisplayName();
        };
    }

    private void confirmTransition(OrderStatus targetStatus) {
        Dialog confirmDialog = new Dialog();
        confirmDialog.setHeaderTitle("Confirm Action");

        VerticalLayout content = new VerticalLayout();
        content.add(new Span("Are you sure you want to change the order status to " +
                targetStatus.getDisplayName() + "?"));

        Button confirmButton = new Button("Confirm", e -> {
            performTransition(targetStatus);
            confirmDialog.close();
        });
        confirmButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button cancelButton = new Button("Cancel", e -> confirmDialog.close());

        HorizontalLayout buttons = new HorizontalLayout(cancelButton, confirmButton);
        content.add(buttons);

        confirmDialog.add(content);
        confirmDialog.open();
    }

    private void performTransition(OrderStatus targetStatus) {
        try {
            switch (targetStatus) {
                case PLACED -> orderService.placeOrder(orderId);
                case CONFIRMED -> orderService.confirmOrder(orderId);
                case SHIPPED -> orderService.shipOrder(orderId);
                case DELIVERED -> orderService.deliverOrder(orderId);
                case CANCELLED -> orderService.cancelOrder(orderId);
            }

            Notification.show("Order status updated successfully", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

            refreshOrder();
        } catch (Exception e) {
            Notification.show("Error updating order: " + e.getMessage(), 5000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private void saveNotes() {
        try {
            orderService.updateNotes(orderId, notesField.getValue());

            Notification.show("Notes saved successfully", 2000, Notification.Position.BOTTOM_START)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

            refreshOrder();
        } catch (Exception e) {
            Notification.show("Error saving notes: " + e.getMessage(), 5000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private void editOrder() {
        // For simplicity, navigate to create view with order ID
        // In a full implementation, you'd create a dedicated edit view
        Notification.show("Edit functionality: You can add items or modify the order in the creation view",
                3000, Notification.Position.MIDDLE);
    }

    private void refreshOrder() {
        loadOrder();
        buildUI();
    }

    private void applyStatusTheme(Span badge, OrderStatus status) {
        String theme = switch (status) {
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
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);

        UI ui = attachEvent.getUI();

        broadcasterRegistration = OrderBroadcaster.register(message -> {
            if (message.orderId().equals(orderId)) {
                ui.access(() -> {
                    Notification.show(message.message(), 3000, Notification.Position.BOTTOM_END)
                            .addThemeVariants(NotificationVariant.LUMO_CONTRAST);
                    refreshOrder();
                });
            }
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
