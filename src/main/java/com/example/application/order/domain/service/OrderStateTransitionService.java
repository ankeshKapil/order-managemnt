package com.example.application.order.domain.service;

import com.example.application.order.domain.Order;
import com.example.application.order.domain.OrderStatus;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Domain service for managing order state transitions and business rules
 */
@Service
public class OrderStateTransitionService {

    public boolean canTransition(OrderStatus currentStatus, OrderStatus targetStatus) {
        return currentStatus.canTransitionTo(targetStatus);
    }

    public List<OrderStatus> getAvailableTransitions(OrderStatus currentStatus) {
        return switch (currentStatus) {
            case DRAFT -> List.of(OrderStatus.PLACED, OrderStatus.CANCELLED);
            case PLACED -> List.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED);
            case CONFIRMED -> List.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED);
            case SHIPPED -> List.of(OrderStatus.DELIVERED);
            case DELIVERED, CANCELLED -> List.of();
        };
    }

    public void validateOrderCanBePlaced(Order order) {
        if (order.getItems().isEmpty()) {
            throw new IllegalStateException("Cannot place an order without items");
        }

        if (order.getStatus() != OrderStatus.DRAFT) {
            throw new IllegalStateException("Only draft orders can be placed");
        }

        if (order.calculateTotal().isNegative()) {
            throw new IllegalStateException("Order total cannot be negative");
        }
    }

    public void validateOrderCanBeModified(Order order) {
        if (!order.getStatus().isEditable()) {
            throw new IllegalStateException(
                    "Order cannot be modified in " + order.getStatus() + " status");
        }
    }

    public boolean isOrderFinal(OrderStatus status) {
        return status.isFinal();
    }
}
