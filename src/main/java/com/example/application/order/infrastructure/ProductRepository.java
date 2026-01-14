package com.example.application.order.infrastructure;

import com.example.application.order.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findBySku(String sku);

    List<Product> findByActiveTrue();

    @Query("SELECT p FROM Product p WHERE p.active = true AND (p.name LIKE %:searchTerm% OR p.sku LIKE %:searchTerm%)")
    List<Product> searchActiveProducts(@Param("searchTerm") String searchTerm);

    boolean existsBySku(String sku);
}
