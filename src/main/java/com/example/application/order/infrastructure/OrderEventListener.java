package com.example.application.order.infrastructure;

import com.example.application.order.domain.event.OrderCreatedEvent;
import com.example.application.order.domain.event.OrderStateChangedEvent;
import com.example.application.order.domain.event.OrderUpdatedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Listens to domain events and broadcasts them to UI sessions
 */
@Component
public class OrderEventListener {

    @EventListener
    public void handleOrderCreated(OrderCreatedEvent event) {
        OrderBroadcaster.broadcast(new OrderBroadcaster.OrderUpdateMessage(
                event.orderId(),
                OrderBroadcaster.UpdateType.CREATED,
                "New order created"
        ));
    }

    @EventListener
    public void handleOrderUpdated(OrderUpdatedEvent event) {
        OrderBroadcaster.broadcast(new OrderBroadcaster.OrderUpdateMessage(
                event.orderId(),
                OrderBroadcaster.UpdateType.UPDATED,
                event.updateType()
        ));
    }

    @EventListener
    public void handleOrderStateChanged(OrderStateChangedEvent event) {
        OrderBroadcaster.broadcast(new OrderBroadcaster.OrderUpdateMessage(
                event.orderId(),
                OrderBroadcaster.UpdateType.STATUS_CHANGED,
                "Order status changed to " + event.newStatus().getDisplayName()
        ));
    }
}
