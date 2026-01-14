package com.example.application.order.domain.event;

import java.time.LocalDateTime;
import java.util.UUID;

public record OrderUpdatedEvent(
        UUID eventId,
        UUID orderId,
        UUID customerId,
        String updateType,
        LocalDateTime occurredOn
) implements DomainEvent {

    public OrderUpdatedEvent(UUID orderId, UUID customerId, String updateType) {
        this(UUID.randomUUID(), orderId, customerId, updateType, LocalDateTime.now());
    }

    @Override
    public String getEventType() {
        return "OrderUpdated";
    }
}
