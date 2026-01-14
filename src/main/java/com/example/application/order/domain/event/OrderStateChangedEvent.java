package com.example.application.order.domain.event;

import com.example.application.order.domain.OrderStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record OrderStateChangedEvent(
        UUID eventId,
        UUID orderId,
        OrderStatus oldStatus,
        OrderStatus newStatus,
        LocalDateTime occurredOn
) implements DomainEvent {

    public OrderStateChangedEvent(UUID orderId, OrderStatus oldStatus, OrderStatus newStatus) {
        this(UUID.randomUUID(), orderId, oldStatus, newStatus, LocalDateTime.now());
    }

    @Override
    public String getEventType() {
        return "OrderStateChanged";
    }
}
