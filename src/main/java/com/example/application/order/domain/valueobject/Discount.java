package com.example.application.order.domain.valueobject;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.math.BigDecimal;
import java.util.Objects;

@Embeddable
public class Discount {

    public enum DiscountType {
        PERCENTAGE,
        FIXED_AMOUNT
    }

    @Enumerated(EnumType.STRING)
    private DiscountType type;

    private BigDecimal value;

    private String description;

    protected Discount() {
        // For JPA
    }

    public Discount(DiscountType type, BigDecimal value, String description) {
        if (type == null) {
            throw new IllegalArgumentException("Discount type cannot be null");
        }
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Discount value cannot be null or negative");
        }
        if (type == DiscountType.PERCENTAGE && value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Percentage discount cannot exceed 100%");
        }

        this.type = type;
        this.value = value;
        this.description = description;
    }

    public Money apply(Money originalPrice) {
        if (type == DiscountType.PERCENTAGE) {
            BigDecimal discountAmount = originalPrice.getAmount()
                    .multiply(value)
                    .divide(BigDecimal.valueOf(100), 2, BigDecimal.ROUND_HALF_UP);
            return originalPrice.subtract(new Money(discountAmount, originalPrice.getCurrency()));
        } else {
            return originalPrice.subtract(new Money(value, originalPrice.getCurrency()));
        }
    }

    public Money calculateDiscountAmount(Money originalPrice) {
        if (type == DiscountType.PERCENTAGE) {
            BigDecimal discountAmount = originalPrice.getAmount()
                    .multiply(value)
                    .divide(BigDecimal.valueOf(100), 2, BigDecimal.ROUND_HALF_UP);
            return new Money(discountAmount, originalPrice.getCurrency());
        } else {
            return new Money(value, originalPrice.getCurrency());
        }
    }

    public DiscountType getType() {
        return type;
    }

    public BigDecimal getValue() {
        return value;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Discount discount = (Discount) o;
        return type == discount.type &&
                Objects.equals(value, discount.value) &&
                Objects.equals(description, discount.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, value, description);
    }

    @Override
    public String toString() {
        if (type == DiscountType.PERCENTAGE) {
            return value + "% off" + (description != null ? " (" + description + ")" : "");
        } else {
            return value + " off" + (description != null ? " (" + description + ")" : "");
        }
    }

    public static Discount noDiscount() {
        return new Discount(DiscountType.FIXED_AMOUNT, BigDecimal.ZERO, "No discount");
    }
}
