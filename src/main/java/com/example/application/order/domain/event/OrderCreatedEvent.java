package com.example.application.order.domain.event;

import java.time.LocalDateTime;
import java.util.UUID;

public record OrderCreatedEvent(
        UUID eventId,
        UUID orderId,
        UUID customerId,
        LocalDateTime occurredOn
) implements DomainEvent {

    public OrderCreatedEvent(UUID orderId, UUID customerId) {
        this(UUID.randomUUID(), orderId, customerId, LocalDateTime.now());
    }

    @Override
    public String getEventType() {
        return "OrderCreated";
    }
}
