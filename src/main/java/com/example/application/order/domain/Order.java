package com.example.application.order.domain;

import com.example.application.order.domain.event.OrderStateChangedEvent;
import com.example.application.order.domain.valueobject.Address;
import com.example.application.order.domain.valueobject.Discount;
import com.example.application.order.domain.valueobject.Money;
import com.example.application.order.domain.valueobject.OrderItem;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    private UUID customerId;

    @NotNull
    private String customerName;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "order_id")
    private List<OrderItem> items = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @NotNull
    private OrderStatus status;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "street", column = @Column(name = "shipping_street")),
            @AttributeOverride(name = "city", column = @Column(name = "shipping_city")),
            @AttributeOverride(name = "state", column = @Column(name = "shipping_state")),
            @AttributeOverride(name = "postalCode", column = @Column(name = "shipping_postal_code")),
            @AttributeOverride(name = "country", column = @Column(name = "shipping_country"))
    })
    private Address shippingAddress;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "type", column = @Column(name = "order_discount_type")),
            @AttributeOverride(name = "value", column = @Column(name = "order_discount_value")),
            @AttributeOverride(name = "description", column = @Column(name = "order_discount_description"))
    })
    private Discount orderDiscount;

    @Column(length = 2000)
    private String notes;

    @NotNull
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private LocalDateTime placedAt;

    private LocalDateTime confirmedAt;

    private LocalDateTime shippedAt;

    private LocalDateTime deliveredAt;

    private LocalDateTime cancelledAt;

    @Version
    private Long version;

    @Transient
    private List<Object> domainEvents = new ArrayList<>();

    protected Order() {
        // For JPA
    }

    public Order(UUID customerId, String customerName, Address shippingAddress) {
        if (customerId == null) {
            throw new IllegalArgumentException("Customer ID cannot be null");
        }
        if (customerName == null || customerName.isBlank()) {
            throw new IllegalArgumentException("Customer name cannot be null or empty");
        }
        if (shippingAddress == null) {
            throw new IllegalArgumentException("Shipping address cannot be null");
        }

        this.customerId = customerId;
        this.customerName = customerName;
        this.shippingAddress = shippingAddress;
        this.status = OrderStatus.DRAFT;
        this.orderDiscount = Discount.noDiscount();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Order Item Management
    public void addItem(OrderItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Order item cannot be null");
        }
        if (!status.isEditable()) {
            throw new IllegalStateException("Cannot modify order in " + status + " status");
        }

        items.add(item);
        this.updatedAt = LocalDateTime.now();
    }

    public void removeItem(UUID itemId) {
        if (!status.isEditable()) {
            throw new IllegalStateException("Cannot modify order in " + status + " status");
        }

        items.removeIf(item -> item.getId().equals(itemId));
        this.updatedAt = LocalDateTime.now();
    }

    public void updateItemQuantity(UUID itemId, int newQuantity) {
        if (!status.isEditable()) {
            throw new IllegalStateException("Cannot modify order in " + status + " status");
        }

        OrderItem item = items.stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));

        item.updateQuantity(newQuantity);
        this.updatedAt = LocalDateTime.now();
    }

    public void updateItemPrice(UUID itemId, Money newPrice) {
        if (!status.isEditable()) {
            throw new IllegalStateException("Cannot modify order in " + status + " status");
        }

        OrderItem item = items.stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));

        item.updateUnitPrice(newPrice);
        this.updatedAt = LocalDateTime.now();
    }

    public void applyItemDiscount(UUID itemId, Discount discount) {
        if (!status.isEditable()) {
            throw new IllegalStateException("Cannot modify order in " + status + " status");
        }

        OrderItem item = items.stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));

        item.applyDiscount(discount);
        this.updatedAt = LocalDateTime.now();
    }

    // Order-level Discount
    public void applyOrderDiscount(Discount discount) {
        if (!status.isEditable()) {
            throw new IllegalStateException("Cannot modify order in " + status + " status");
        }

        this.orderDiscount = discount != null ? discount : Discount.noDiscount();
        this.updatedAt = LocalDateTime.now();
    }

    // Price Calculations
    public Money calculateSubtotal() {
        if (items.isEmpty()) {
            return Money.zero();
        }

        Money subtotal = Money.zero(items.get(0).getUnitPrice().getCurrency());
        for (OrderItem item : items) {
            subtotal = subtotal.add(item.calculateTotal());
        }
        return subtotal;
    }

    public Money calculateTotal() {
        Money subtotal = calculateSubtotal();
        return orderDiscount.apply(subtotal);
    }

    public Money getOrderDiscountAmount() {
        return orderDiscount.calculateDiscountAmount(calculateSubtotal());
    }

    // State Transitions
    public void placeOrder() {
        transitionTo(OrderStatus.PLACED);
        this.placedAt = LocalDateTime.now();
    }

    public void confirm() {
        transitionTo(OrderStatus.CONFIRMED);
        this.confirmedAt = LocalDateTime.now();
    }

    public void ship() {
        transitionTo(OrderStatus.SHIPPED);
        this.shippedAt = LocalDateTime.now();
    }

    public void deliver() {
        transitionTo(OrderStatus.DELIVERED);
        this.deliveredAt = LocalDateTime.now();
    }

    public void cancel() {
        transitionTo(OrderStatus.CANCELLED);
        this.cancelledAt = LocalDateTime.now();
    }

    private void transitionTo(OrderStatus newStatus) {
        if (!status.canTransitionTo(newStatus)) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to " + newStatus);
        }

        OrderStatus oldStatus = this.status;
        this.status = newStatus;
        this.updatedAt = LocalDateTime.now();

        // Register domain event
        registerEvent(new OrderStateChangedEvent(this.id, oldStatus, newStatus));
    }

    // Address and Notes
    public void updateShippingAddress(Address newAddress) {
        if (!status.isEditable()) {
            throw new IllegalStateException("Cannot modify order in " + status + " status");
        }
        if (newAddress == null) {
            throw new IllegalArgumentException("Shipping address cannot be null");
        }

        this.shippingAddress = newAddress;
        this.updatedAt = LocalDateTime.now();
    }

    public void updateNotes(String notes) {
        this.notes = notes;
        this.updatedAt = LocalDateTime.now();
    }

    // Domain Events
    private void registerEvent(Object event) {
        this.domainEvents.add(event);
    }

    public List<Object> getDomainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

    // Getters
    public UUID getId() {
        return id;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Address getShippingAddress() {
        return shippingAddress;
    }

    public Discount getOrderDiscount() {
        return orderDiscount;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDateTime getPlacedAt() {
        return placedAt;
    }

    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }

    public LocalDateTime getShippedAt() {
        return shippedAt;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public Long getVersion() {
        return version;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Order order = (Order) o;
        return Objects.equals(id, order.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
