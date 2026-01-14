package com.example.application.order.domain.valueobject;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    private UUID productId;

    @NotNull
    private String productName;

    @Min(1)
    private int quantity;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "amount", column = @Column(name = "unit_price_amount")),
            @AttributeOverride(name = "currency", column = @Column(name = "unit_price_currency"))
    })
    private Money unitPrice;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "type", column = @Column(name = "discount_type")),
            @AttributeOverride(name = "value", column = @Column(name = "discount_value")),
            @AttributeOverride(name = "description", column = @Column(name = "discount_description"))
    })
    private Discount discount;

    @Version
    private Long version;

    protected OrderItem() {
        // For JPA
    }

    public OrderItem(UUID productId, String productName, int quantity, Money unitPrice, Discount discount) {
        if (productId == null) {
            throw new IllegalArgumentException("Product ID cannot be null");
        }
        if (productName == null || productName.isBlank()) {
            throw new IllegalArgumentException("Product name cannot be null or empty");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }
        if (unitPrice == null) {
            throw new IllegalArgumentException("Unit price cannot be null");
        }

        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.discount = discount != null ? discount : Discount.noDiscount();
    }

    public OrderItem(UUID productId, String productName, int quantity, Money unitPrice) {
        this(productId, productName, quantity, unitPrice, Discount.noDiscount());
    }

    public Money calculateSubtotal() {
        return unitPrice.multiply(quantity);
    }

    public Money calculateTotal() {
        Money subtotal = calculateSubtotal();
        return discount.apply(subtotal);
    }

    public Money getDiscountAmount() {
        return discount.calculateDiscountAmount(calculateSubtotal());
    }

    public void updateQuantity(int newQuantity) {
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }
        this.quantity = newQuantity;
    }

    public void updateUnitPrice(Money newUnitPrice) {
        if (newUnitPrice == null) {
            throw new IllegalArgumentException("Unit price cannot be null");
        }
        this.unitPrice = newUnitPrice;
    }

    public void applyDiscount(Discount newDiscount) {
        this.discount = newDiscount != null ? newDiscount : Discount.noDiscount();
    }

    public UUID getId() {
        return id;
    }

    public UUID getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public int getQuantity() {
        return quantity;
    }

    public Money getUnitPrice() {
        return unitPrice;
    }

    public Discount getDiscount() {
        return discount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        OrderItem orderItem = (OrderItem) o;
        return Objects.equals(id, orderItem.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
