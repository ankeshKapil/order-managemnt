package com.example.application.order.application;

import com.example.application.order.domain.*;
import com.example.application.order.domain.event.OrderCreatedEvent;
import com.example.application.order.domain.event.OrderStateChangedEvent;
import com.example.application.order.domain.event.OrderUpdatedEvent;
import com.example.application.order.domain.service.OrderPricingService;
import com.example.application.order.domain.service.OrderStateTransitionService;
import com.example.application.order.domain.valueobject.*;
import com.example.application.order.infrastructure.CustomerRepository;
import com.example.application.order.infrastructure.OrderRepository;
import com.example.application.order.infrastructure.ProductRepository;
import jakarta.persistence.OptimisticLockException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final OrderPricingService pricingService;
    private final OrderStateTransitionService stateTransitionService;
    private final ApplicationEventPublisher eventPublisher;

    public OrderService(OrderRepository orderRepository,
                        CustomerRepository customerRepository,
                        ProductRepository productRepository,
                        OrderPricingService pricingService,
                        OrderStateTransitionService stateTransitionService,
                        ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.pricingService = pricingService;
        this.stateTransitionService = stateTransitionService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Order createOrder(UUID customerId, Address shippingAddress) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + customerId));

        Order order = new Order(customer.getId(), customer.getName(), shippingAddress);
        Order savedOrder = orderRepository.save(order);

        eventPublisher.publishEvent(new OrderCreatedEvent(savedOrder.getId(), customerId));

        return savedOrder;
    }

    @Transactional
    public void addItemToOrder(UUID orderId, UUID productId, int quantity, Discount itemDiscount) {
        Order order = getOrderById(orderId);
        stateTransitionService.validateOrderCanBeModified(order);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));

        if (!product.isActive()) {
            throw new IllegalStateException("Cannot add inactive product to order");
        }

        OrderItem item = new OrderItem(product.getId(), product.getName(),
                quantity, product.getPrice(), itemDiscount);

        order.addItem(item);
        orderRepository.save(order);

        eventPublisher.publishEvent(new OrderUpdatedEvent(orderId, order.getCustomerId(), "Item added"));
    }

    @Transactional
    public void removeItemFromOrder(UUID orderId, UUID itemId) {
        Order order = getOrderById(orderId);
        stateTransitionService.validateOrderCanBeModified(order);

        order.removeItem(itemId);
        orderRepository.save(order);

        eventPublisher.publishEvent(new OrderUpdatedEvent(orderId, order.getCustomerId(), "Item removed"));
    }

    @Transactional
    public void updateItemQuantity(UUID orderId, UUID itemId, int newQuantity) {
        Order order = getOrderById(orderId);
        stateTransitionService.validateOrderCanBeModified(order);

        order.updateItemQuantity(itemId, newQuantity);
        orderRepository.save(order);

        eventPublisher.publishEvent(new OrderUpdatedEvent(orderId, order.getCustomerId(), "Quantity updated"));
    }

    @Transactional
    public void updateItemPrice(UUID orderId, UUID itemId, Money newPrice) {
        Order order = getOrderById(orderId);
        stateTransitionService.validateOrderCanBeModified(order);

        if (!pricingService.isPriceValid(newPrice)) {
            throw new IllegalArgumentException("Invalid price");
        }

        order.updateItemPrice(itemId, newPrice);
        orderRepository.save(order);

        eventPublisher.publishEvent(new OrderUpdatedEvent(orderId, order.getCustomerId(), "Price overridden"));
    }

    @Transactional
    public void applyOrderDiscount(UUID orderId, Discount discount) {
        Order order = getOrderById(orderId);
        stateTransitionService.validateOrderCanBeModified(order);

        order.applyOrderDiscount(discount);
        orderRepository.save(order);

        eventPublisher.publishEvent(new OrderUpdatedEvent(orderId, order.getCustomerId(), "Discount applied"));
    }

    @Transactional
    public void updateShippingAddress(UUID orderId, Address newAddress) {
        Order order = getOrderById(orderId);
        stateTransitionService.validateOrderCanBeModified(order);

        order.updateShippingAddress(newAddress);
        orderRepository.save(order);

        eventPublisher.publishEvent(new OrderUpdatedEvent(orderId, order.getCustomerId(), "Address updated"));
    }

    @Transactional
    public void updateNotes(UUID orderId, String notes) {
        Order order = getOrderById(orderId);

        order.updateNotes(notes);
        orderRepository.save(order);

        eventPublisher.publishEvent(new OrderUpdatedEvent(orderId, order.getCustomerId(), "Notes updated"));
    }

    @Transactional
    public void placeOrder(UUID orderId) {
        Order order = getOrderById(orderId);
        stateTransitionService.validateOrderCanBePlaced(order);

        order.placeOrder();
        orderRepository.save(order);

        publishDomainEvents(order);
    }

    @Transactional
    public void confirmOrder(UUID orderId) {
        Order order = getOrderById(orderId);
        order.confirm();
        orderRepository.save(order);

        publishDomainEvents(order);
    }

    @Transactional
    public void shipOrder(UUID orderId) {
        Order order = getOrderById(orderId);
        order.ship();
        orderRepository.save(order);

        publishDomainEvents(order);
    }

    @Transactional
    public void deliverOrder(UUID orderId) {
        Order order = getOrderById(orderId);
        order.deliver();
        orderRepository.save(order);

        publishDomainEvents(order);
    }

    @Transactional
    public void cancelOrder(UUID orderId) {
        Order order = getOrderById(orderId);
        order.cancel();
        orderRepository.save(order);

        publishDomainEvents(order);
    }

    @Transactional(readOnly = true)
    public Order getOrderById(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
    }

    @Transactional(readOnly = true)
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Order> getOrdersByCustomer(UUID customerId) {
        return orderRepository.findByCustomerId(customerId);
    }

    @Transactional(readOnly = true)
    public List<Order> getOrdersByStatus(OrderStatus status) {
        return orderRepository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<Order> searchOrders(String searchTerm) {
        if (searchTerm == null || searchTerm.isBlank()) {
            return getAllOrders();
        }
        return orderRepository.searchOrders(searchTerm);
    }

    @Transactional(readOnly = true)
    public List<OrderStatus> getAvailableTransitions(UUID orderId) {
        Order order = getOrderById(orderId);
        return stateTransitionService.getAvailableTransitions(order.getStatus());
    }

    private void publishDomainEvents(Order order) {
        for (Object event : order.getDomainEvents()) {
            eventPublisher.publishEvent(event);
        }
        order.clearDomainEvents();
    }

    @Transactional
    public Order saveOrder(Order order) {
        try {
            return orderRepository.save(order);
        } catch (OptimisticLockException e) {
            throw new ConcurrentModificationException(
                    "Order was modified by another user. Please refresh and try again.");
        }
    }

    public static class ConcurrentModificationException extends RuntimeException {
        public ConcurrentModificationException(String message) {
            super(message);
        }
    }
}
