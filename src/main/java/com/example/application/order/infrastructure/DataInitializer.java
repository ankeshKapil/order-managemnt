package com.example.application.order.infrastructure;

import com.example.application.order.application.CustomerService;
import com.example.application.order.application.OrderService;
import com.example.application.order.application.ProductService;
import com.example.application.order.domain.Customer;
import com.example.application.order.domain.Product;
import com.example.application.order.domain.valueobject.Address;
import com.example.application.order.domain.valueobject.Discount;
import com.example.application.order.domain.valueobject.Money;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    public CommandLineRunner loadSampleData(CustomerService customerService,
                                             ProductService productService,
                                             OrderService orderService) {
        return args -> {
            log.info("Loading sample data...");

            // Create sample customers
            Customer customer1 = customerService.createCustomer(
                    "John Doe",
                    "john.doe@example.com",
                    "+1-555-0101",
                    new Address("123 Main St", "New York", "NY", "10001", "USA"),
                    new Address("123 Main St", "New York", "NY", "10001", "USA")
            );

            Customer customer2 = customerService.createCustomer(
                    "Jane Smith",
                    "jane.smith@example.com",
                    "+1-555-0102",
                    new Address("456 Oak Ave", "Los Angeles", "CA", "90001", "USA"),
                    new Address("789 Pine Blvd", "Los Angeles", "CA", "90002", "USA")
            );

            Customer customer3 = customerService.createCustomer(
                    "Bob Johnson",
                    "bob.johnson@example.com",
                    "+1-555-0103",
                    new Address("321 Elm St", "Chicago", "IL", "60601", "USA"),
                    new Address("321 Elm St", "Chicago", "IL", "60601", "USA")
            );

            log.info("Created {} customers", 3);

            // Create sample products
            Product product1 = productService.createProduct(
                    "Laptop Pro 15",
                    "High-performance laptop with 15-inch display",
                    "LAP-PRO-15",
                    new Money(BigDecimal.valueOf(1299.99))
            );

            Product product2 = productService.createProduct(
                    "Wireless Mouse",
                    "Ergonomic wireless mouse with precision tracking",
                    "MOUSE-W-001",
                    new Money(BigDecimal.valueOf(29.99))
            );

            Product product3 = productService.createProduct(
                    "Mechanical Keyboard",
                    "RGB mechanical keyboard with cherry switches",
                    "KEYB-MECH-RGB",
                    new Money(BigDecimal.valueOf(149.99))
            );

            Product product4 = productService.createProduct(
                    "USB-C Hub",
                    "7-in-1 USB-C hub with HDMI and ethernet",
                    "HUB-USBC-7",
                    new Money(BigDecimal.valueOf(59.99))
            );

            Product product5 = productService.createProduct(
                    "Monitor 27\"",
                    "4K UHD 27-inch monitor with HDR support",
                    "MON-27-4K",
                    new Money(BigDecimal.valueOf(449.99))
            );

            Product product6 = productService.createProduct(
                    "Webcam HD",
                    "1080p HD webcam with built-in microphone",
                    "CAM-HD-1080",
                    new Money(BigDecimal.valueOf(79.99))
            );

            log.info("Created {} products", 6);

            // Create sample orders

            // Order 1: PLACED status
            var order1 = orderService.createOrder(customer1.getId(), customer1.getShippingAddress());
            orderService.addItemToOrder(order1.getId(), product1.getId(), 1, Discount.noDiscount());
            orderService.addItemToOrder(order1.getId(), product2.getId(), 2, Discount.noDiscount());
            orderService.placeOrder(order1.getId());

            // Order 2: CONFIRMED status
            var order2 = orderService.createOrder(customer2.getId(), customer2.getShippingAddress());
            orderService.addItemToOrder(order2.getId(), product3.getId(), 1, Discount.noDiscount());
            orderService.addItemToOrder(order2.getId(), product4.getId(), 3,
                    new Discount(Discount.DiscountType.PERCENTAGE, BigDecimal.valueOf(10), "Bulk discount"));
            orderService.placeOrder(order2.getId());
            orderService.confirmOrder(order2.getId());

            // Order 3: SHIPPED status
            var order3 = orderService.createOrder(customer3.getId(), customer3.getShippingAddress());
            orderService.addItemToOrder(order3.getId(), product5.getId(), 1, Discount.noDiscount());
            orderService.addItemToOrder(order3.getId(), product6.getId(), 1, Discount.noDiscount());
            orderService.applyOrderDiscount(order3.getId(),
                    new Discount(Discount.DiscountType.PERCENTAGE, BigDecimal.valueOf(5), "First-time customer"));
            orderService.placeOrder(order3.getId());
            orderService.confirmOrder(order3.getId());
            orderService.shipOrder(order3.getId());

            // Order 4: DRAFT status
            var order4 = orderService.createOrder(customer1.getId(), customer1.getShippingAddress());
            orderService.addItemToOrder(order4.getId(), product2.getId(), 5, Discount.noDiscount());
            orderService.updateNotes(order4.getId(), "Customer requested express shipping");

            // Order 5: DELIVERED status
            var order5 = orderService.createOrder(customer2.getId(), customer2.getShippingAddress());
            orderService.addItemToOrder(order5.getId(), product1.getId(), 1, Discount.noDiscount());
            orderService.addItemToOrder(order5.getId(), product3.getId(), 1, Discount.noDiscount());
            orderService.placeOrder(order5.getId());
            orderService.confirmOrder(order5.getId());
            orderService.shipOrder(order5.getId());
            orderService.deliverOrder(order5.getId());

            log.info("Created {} sample orders", 5);
            log.info("Sample data loaded successfully!");
        };
    }
}
