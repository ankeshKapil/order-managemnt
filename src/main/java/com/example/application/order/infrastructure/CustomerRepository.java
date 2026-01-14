package com.example.application.order.infrastructure;

import com.example.application.order.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Optional<Customer> findByEmail(String email);

    @Query("SELECT c FROM Customer c WHERE c.name LIKE %:searchTerm% OR c.email LIKE %:searchTerm%")
    List<Customer> searchCustomers(@Param("searchTerm") String searchTerm);

    boolean existsByEmail(String email);
}
