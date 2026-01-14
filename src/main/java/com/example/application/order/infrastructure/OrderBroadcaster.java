package com.example.application.order.infrastructure;

import com.vaadin.flow.shared.Registration;

import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Broadcaster for real-time order updates across UI sessions
 */
public class OrderBroadcaster {

    private static final Executor executor = Executors.newSingleThreadExecutor();

    private static final LinkedHashSet<Consumer<OrderUpdateMessage>> listeners = new LinkedHashSet<>();

    public static synchronized Registration register(Consumer<OrderUpdateMessage> listener) {
        listeners.add(listener);
        return () -> {
            synchronized (OrderBroadcaster.class) {
                listeners.remove(listener);
            }
        };
    }

    public static synchronized void broadcast(OrderUpdateMessage message) {
        for (Consumer<OrderUpdateMessage> listener : listeners) {
            executor.execute(() -> listener.accept(message));
        }
    }

    public record OrderUpdateMessage(
            UUID orderId,
            UpdateType updateType,
            String message
    ) {
    }

    public enum UpdateType {
        CREATED,
        UPDATED,
        STATUS_CHANGED,
        DELETED
    }
}
