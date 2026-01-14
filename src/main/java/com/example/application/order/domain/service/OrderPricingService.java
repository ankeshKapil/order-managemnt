package com.example.application.order.domain.service;

import com.example.application.order.domain.Order;
import com.example.application.order.domain.valueobject.Discount;
import com.example.application.order.domain.valueobject.Money;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Domain service for complex pricing calculations
 */
@Service
public class OrderPricingService {

    public Money calculateFinalPrice(Order order) {
        return order.calculateTotal();
    }

    public Money calculateItemsSubtotal(Order order) {
        return order.calculateSubtotal();
    }

    public Money calculateTotalDiscount(Order order) {
        Money itemDiscounts = Money.zero();

        for (var item : order.getItems()) {
            itemDiscounts = itemDiscounts.add(item.getDiscountAmount());
        }

        Money orderDiscount = order.getOrderDiscountAmount();
        return itemDiscounts.add(orderDiscount);
    }

    public Discount calculateVolumeDiscount(int totalItems) {
        if (totalItems >= 100) {
            return new Discount(Discount.DiscountType.PERCENTAGE,
                    BigDecimal.valueOf(15), "Bulk order discount (100+ items)");
        } else if (totalItems >= 50) {
            return new Discount(Discount.DiscountType.PERCENTAGE,
                    BigDecimal.valueOf(10), "Volume discount (50+ items)");
        } else if (totalItems >= 20) {
            return new Discount(Discount.DiscountType.PERCENTAGE,
                    BigDecimal.valueOf(5), "Volume discount (20+ items)");
        }
        return Discount.noDiscount();
    }

    public boolean isPriceValid(Money price) {
        return price != null && !price.isNegative();
    }
}
