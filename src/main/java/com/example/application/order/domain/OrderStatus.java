package com.example.application.order.domain;

public enum OrderStatus {
    DRAFT("Draft", "Order is being created"),
    PLACED("Placed", "Order has been placed"),
    CONFIRMED("Confirmed", "Order has been confirmed"),
    SHIPPED("Shipped", "Order has been shipped"),
    DELIVERED("Delivered", "Order has been delivered"),
    CANCELLED("Cancelled", "Order has been cancelled");

    private final String displayName;
    private final String description;

    OrderStatus(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public boolean canTransitionTo(OrderStatus newStatus) {
        return switch (this) {
            case DRAFT -> newStatus == PLACED || newStatus == CANCELLED;
            case PLACED -> newStatus == CONFIRMED || newStatus == CANCELLED;
            case CONFIRMED -> newStatus == SHIPPED || newStatus == CANCELLED;
            case SHIPPED -> newStatus == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    public boolean isEditable() {
        return this == DRAFT || this == PLACED;
    }

    public boolean isFinal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
