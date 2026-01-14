package com.example.application.order.ui;

import com.example.application.order.application.CustomerService;
import com.example.application.order.application.OrderService;
import com.example.application.order.application.ProductService;
import com.example.application.order.domain.Customer;
import com.example.application.order.domain.Order;
import com.example.application.order.domain.Product;
import com.example.application.order.domain.valueobject.Address;
import com.example.application.order.domain.valueobject.Discount;
import com.example.application.order.domain.valueobject.Money;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@PageTitle("Create Order")
@Route(value = "orders/create")
@Menu(order = 1, icon = LineAwesomeIconUrl.PLUS_CIRCLE_SOLID)
public class OrderCreationView extends VerticalLayout {

    private final OrderService orderService;
    private final CustomerService customerService;
    private final ProductService productService;

    private ComboBox<Customer> customerComboBox;
    private TextField customerNameField;
    private TextField customerEmailField;
    private TextField customerPhoneField;

    private TextField shippingStreet;
    private TextField shippingCity;
    private TextField shippingState;
    private TextField shippingPostalCode;
    private TextField shippingCountry;

    private ComboBox<Product> productComboBox;
    private IntegerField quantityField;
    private NumberField unitPriceField;
    private NumberField discountPercentageField;

    private VerticalLayout itemsLayout;
    private List<OrderItemRow> orderItems = new ArrayList<>();

    private NumberField orderDiscountPercentageField;
    private TextArea notesField;

    private H3 totalLabel;
    private Order draftOrder;

    public OrderCreationView(OrderService orderService,
                             CustomerService customerService,
                             ProductService productService) {
        this.orderService = orderService;
        this.customerService = customerService;
        this.productService = productService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        add(new H2("Create New Order"));
        add(createCustomerSection());
        add(createShippingSection());
        add(createItemsSection());
        add(createOrderDiscountSection());
        add(createNotesSection());
        add(createTotalSection());
        add(createActionsSection());
    }

    private FormLayout createCustomerSection() {
        FormLayout layout = new FormLayout();
        layout.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("500px", 2)
        );

        customerComboBox = new ComboBox<>("Select Existing Customer");
        customerComboBox.setItems(customerService.getAllCustomers());
        customerComboBox.setItemLabelGenerator(c -> c.getName() + " (" + c.getEmail() + ")");
        customerComboBox.setClearButtonVisible(true);
        customerComboBox.addValueChangeListener(e -> {
            Customer customer = e.getValue();
            if (customer != null) {
                customerNameField.setValue(customer.getName());
                customerEmailField.setValue(customer.getEmail());
                customerPhoneField.setValue(customer.getPhone() != null ? customer.getPhone() : "");
                populateAddressFields(customer.getShippingAddress());

                customerNameField.setReadOnly(true);
                customerEmailField.setReadOnly(true);
            } else {
                customerNameField.setReadOnly(false);
                customerEmailField.setReadOnly(false);
            }
        });

        customerNameField = new TextField("Customer Name");
        customerNameField.setRequired(true);

        customerEmailField = new TextField("Customer Email");
        customerEmailField.setRequired(true);

        customerPhoneField = new TextField("Customer Phone");

        layout.add(customerComboBox, 2);
        layout.add(customerNameField, customerEmailField);
        layout.add(customerPhoneField, 1);

        return layout;
    }

    private void populateAddressFields(Address address) {
        shippingStreet.setValue(address.getStreet());
        shippingCity.setValue(address.getCity());
        shippingState.setValue(address.getState());
        shippingPostalCode.setValue(address.getPostalCode());
        shippingCountry.setValue(address.getCountry());
    }

    private FormLayout createShippingSection() {
        FormLayout layout = new FormLayout();
        layout.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("500px", 2)
        );

        shippingStreet = new TextField("Street");
        shippingStreet.setRequired(true);

        shippingCity = new TextField("City");
        shippingCity.setRequired(true);

        shippingState = new TextField("State");
        shippingState.setRequired(true);

        shippingPostalCode = new TextField("Postal Code");
        shippingPostalCode.setRequired(true);

        shippingCountry = new TextField("Country");
        shippingCountry.setRequired(true);
        shippingCountry.setValue("USA");

        layout.add(new H3("Shipping Address"), 2);
        layout.add(shippingStreet, 2);
        layout.add(shippingCity, shippingState);
        layout.add(shippingPostalCode, shippingCountry);

        return layout;
    }

    private VerticalLayout createItemsSection() {
        VerticalLayout section = new VerticalLayout();
        section.setSpacing(true);
        section.setPadding(false);

        section.add(new H3("Order Items"));

        FormLayout addItemLayout = new FormLayout();
        addItemLayout.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("500px", 4)
        );

        productComboBox = new ComboBox<>("Product");
        productComboBox.setItems(productService.getActiveProducts());
        productComboBox.setItemLabelGenerator(p -> p.getName() + " - " + p.getPrice());
        productComboBox.addValueChangeListener(e -> {
            if (e.getValue() != null) {
                unitPriceField.setValue(e.getValue().getPrice().getAmount().doubleValue());
            }
        });

        quantityField = new IntegerField("Quantity");
        quantityField.setValue(1);
        quantityField.setMin(1);
        quantityField.setStepButtonsVisible(true);

        unitPriceField = new NumberField("Unit Price");
        unitPriceField.setPrefixComponent(new com.vaadin.flow.component.html.Span("$"));

        discountPercentageField = new NumberField("Discount %");
        discountPercentageField.setValue(0.0);
        discountPercentageField.setMin(0);
        discountPercentageField.setMax(100);

        Button addItemButton = new Button("Add Item", e -> addItem());
        addItemButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        addItemLayout.add(productComboBox, quantityField, unitPriceField, discountPercentageField);

        itemsLayout = new VerticalLayout();
        itemsLayout.setSpacing(true);
        itemsLayout.setPadding(false);

        section.add(addItemLayout, addItemButton, itemsLayout);

        return section;
    }

    private void addItem() {
        if (productComboBox.getValue() == null) {
            Notification.show("Please select a product", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }

        if (draftOrder == null) {
            createDraftOrder();
        }

        Product product = productComboBox.getValue();
        int quantity = quantityField.getValue();
        Money unitPrice = new Money(BigDecimal.valueOf(unitPriceField.getValue()));

        Discount itemDiscount = Discount.noDiscount();
        if (discountPercentageField.getValue() > 0) {
            itemDiscount = new Discount(Discount.DiscountType.PERCENTAGE,
                    BigDecimal.valueOf(discountPercentageField.getValue()), "Item discount");
        }

        orderService.addItemToOrder(draftOrder.getId(), product.getId(), quantity, itemDiscount);
        draftOrder = orderService.getOrderById(draftOrder.getId());

        OrderItemRow itemRow = new OrderItemRow(
                product.getName(),
                quantity,
                unitPrice,
                itemDiscount,
                () -> removeItem(draftOrder.getItems().get(orderItems.size()).getId())
        );

        orderItems.add(itemRow);
        itemsLayout.add(itemRow);

        productComboBox.clear();
        quantityField.setValue(1);
        discountPercentageField.setValue(0.0);

        updateTotal();

        Notification.show("Item added successfully", 2000, Notification.Position.BOTTOM_START)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private void createDraftOrder() {
        try {
            Customer customer = getOrCreateCustomer();
            Address shippingAddress = getShippingAddress();

            draftOrder = orderService.createOrder(customer.getId(), shippingAddress);

            Notification.show("Draft order created", 2000, Notification.Position.BOTTOM_START)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        } catch (Exception e) {
            Notification.show("Error creating order: " + e.getMessage(), 5000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            throw e;
        }
    }

    private Customer getOrCreateCustomer() {
        Customer customer = customerComboBox.getValue();

        if (customer == null) {
            String name = customerNameField.getValue();
            String email = customerEmailField.getValue();
            String phone = customerPhoneField.getValue();

            if (name == null || name.isBlank() || email == null || email.isBlank()) {
                throw new IllegalArgumentException("Customer name and email are required");
            }

            Address billingAddress = getShippingAddress();
            customer = customerService.createCustomer(name, email, phone, billingAddress, billingAddress);
        }

        return customer;
    }

    private Address getShippingAddress() {
        return new Address(
                shippingStreet.getValue(),
                shippingCity.getValue(),
                shippingState.getValue(),
                shippingPostalCode.getValue(),
                shippingCountry.getValue()
        );
    }

    private void removeItem(UUID itemId) {
        if (draftOrder != null) {
            orderService.removeItemFromOrder(draftOrder.getId(), itemId);
            draftOrder = orderService.getOrderById(draftOrder.getId());

            orderItems.removeIf(row -> {
                itemsLayout.remove(row);
                return true;
            });

            updateTotal();

            Notification.show("Item removed", 2000, Notification.Position.BOTTOM_START)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        }
    }

    private VerticalLayout createOrderDiscountSection() {
        VerticalLayout section = new VerticalLayout();
        section.setSpacing(false);
        section.setPadding(false);

        orderDiscountPercentageField = new NumberField("Order-Level Discount (%)");
        orderDiscountPercentageField.setValue(0.0);
        orderDiscountPercentageField.setMin(0);
        orderDiscountPercentageField.setMax(100);
        orderDiscountPercentageField.setWidth("300px");
        orderDiscountPercentageField.addValueChangeListener(e -> applyOrderDiscount());

        section.add(orderDiscountPercentageField);
        return section;
    }

    private void applyOrderDiscount() {
        if (draftOrder != null && orderDiscountPercentageField.getValue() != null) {
            Discount discount = Discount.noDiscount();
            if (orderDiscountPercentageField.getValue() > 0) {
                discount = new Discount(Discount.DiscountType.PERCENTAGE,
                        BigDecimal.valueOf(orderDiscountPercentageField.getValue()), "Order discount");
            }

            orderService.applyOrderDiscount(draftOrder.getId(), discount);
            draftOrder = orderService.getOrderById(draftOrder.getId());
            updateTotal();
        }
    }

    private VerticalLayout createNotesSection() {
        VerticalLayout section = new VerticalLayout();
        section.setSpacing(false);
        section.setPadding(false);

        notesField = new TextArea("Notes");
        notesField.setWidth("100%");
        notesField.setMaxLength(2000);

        section.add(notesField);
        return section;
    }

    private VerticalLayout createTotalSection() {
        VerticalLayout section = new VerticalLayout();
        section.setSpacing(false);
        section.setPadding(false);
        section.setAlignItems(Alignment.END);

        totalLabel = new H3("Total: $0.00");
        section.add(totalLabel);

        return section;
    }

    private HorizontalLayout createActionsSection() {
        HorizontalLayout actions = new HorizontalLayout();

        Button saveDraftButton = new Button("Save as Draft", e -> saveDraft());

        Button placeOrderButton = new Button("Place Order", e -> placeOrder());
        placeOrderButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button cancelButton = new Button("Cancel", e -> UI.getCurrent().navigate(OrderListView.class));

        actions.add(cancelButton, saveDraftButton, placeOrderButton);
        return actions;
    }

    private void updateTotal() {
        if (draftOrder != null) {
            Money total = draftOrder.calculateTotal();
            totalLabel.setText("Total: $" + total.getAmount());
        }
    }

    private void saveDraft() {
        try {
            if (draftOrder == null) {
                createDraftOrder();
            }

            if (notesField.getValue() != null && !notesField.getValue().isBlank()) {
                orderService.updateNotes(draftOrder.getId(), notesField.getValue());
            }

            Notification.show("Draft order saved successfully", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

            UI.getCurrent().navigate(OrderListView.class);
        } catch (Exception e) {
            Notification.show("Error saving draft: " + e.getMessage(), 5000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private void placeOrder() {
        try {
            if (draftOrder == null) {
                Notification.show("Please add at least one item to the order", 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }

            if (notesField.getValue() != null && !notesField.getValue().isBlank()) {
                orderService.updateNotes(draftOrder.getId(), notesField.getValue());
            }

            orderService.placeOrder(draftOrder.getId());

            Notification.show("Order placed successfully!", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

            UI.getCurrent().navigate(OrderListView.class);
        } catch (Exception e) {
            Notification.show("Error placing order: " + e.getMessage(), 5000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private static class OrderItemRow extends HorizontalLayout {
        public OrderItemRow(String productName, int quantity, Money unitPrice,
                            Discount discount, Runnable onRemove) {
            setSpacing(true);
            setAlignItems(Alignment.CENTER);
            setWidthFull();

            add(new com.vaadin.flow.component.html.Span(productName));
            add(new com.vaadin.flow.component.html.Span("Qty: " + quantity));
            add(new com.vaadin.flow.component.html.Span("Price: $" + unitPrice.getAmount()));

            if (discount.getValue().compareTo(BigDecimal.ZERO) > 0) {
                add(new com.vaadin.flow.component.html.Span("Discount: " + discount));
            }

            Button removeButton = new Button("Remove", e -> onRemove.run());
            removeButton.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
            add(removeButton);
        }
    }
}
