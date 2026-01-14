package com.example.application.order.application;

import com.example.application.order.domain.Customer;
import com.example.application.order.domain.valueobject.Address;
import com.example.application.order.infrastructure.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public Customer createCustomer(String name, String email, String phone,
                                    Address billingAddress, Address shippingAddress) {
        if (customerRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Customer with email " + email + " already exists");
        }

        Customer customer = new Customer(name, email, phone, billingAddress, shippingAddress);
        return customerRepository.save(customer);
    }

    @Transactional
    public void updateCustomerContact(UUID customerId, String name, String email, String phone) {
        Customer customer = getCustomerById(customerId);

        // Check if email is being changed and if new email already exists
        if (!customer.getEmail().equals(email) && customerRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email " + email + " is already in use");
        }

        customer.updateContactInformation(name, email, phone);
        customerRepository.save(customer);
    }

    @Transactional
    public void updateBillingAddress(UUID customerId, Address newAddress) {
        Customer customer = getCustomerById(customerId);
        customer.updateBillingAddress(newAddress);
        customerRepository.save(customer);
    }

    @Transactional
    public void updateShippingAddress(UUID customerId, Address newAddress) {
        Customer customer = getCustomerById(customerId);
        customer.updateShippingAddress(newAddress);
        customerRepository.save(customer);
    }

    @Transactional(readOnly = true)
    public Customer getCustomerById(UUID customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + customerId));
    }

    @Transactional(readOnly = true)
    public Customer getCustomerByEmail(String email) {
        return customerRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found with email: " + email));
    }

    @Transactional(readOnly = true)
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Customer> searchCustomers(String searchTerm) {
        if (searchTerm == null || searchTerm.isBlank()) {
            return getAllCustomers();
        }
        return customerRepository.searchCustomers(searchTerm);
    }
}
