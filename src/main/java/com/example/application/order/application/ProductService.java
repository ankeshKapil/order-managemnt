package com.example.application.order.application;

import com.example.application.order.domain.Product;
import com.example.application.order.domain.valueobject.Money;
import com.example.application.order.infrastructure.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public Product createProduct(String name, String description, String sku, Money price) {
        if (productRepository.existsBySku(sku)) {
            throw new IllegalArgumentException("Product with SKU " + sku + " already exists");
        }

        Product product = new Product(name, description, sku, price);
        return productRepository.save(product);
    }

    @Transactional
    public void updateProduct(UUID productId, String name, String description, Money price) {
        Product product = getProductById(productId);
        product.updateDetails(name, description, price);
        productRepository.save(product);
    }

    @Transactional
    public void activateProduct(UUID productId) {
        Product product = getProductById(productId);
        product.activate();
        productRepository.save(product);
    }

    @Transactional
    public void deactivateProduct(UUID productId) {
        Product product = getProductById(productId);
        product.deactivate();
        productRepository.save(product);
    }

    @Transactional(readOnly = true)
    public Product getProductById(UUID productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
    }

    @Transactional(readOnly = true)
    public Product getProductBySku(String sku) {
        return productRepository.findBySku(sku)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with SKU: " + sku));
    }

    @Transactional(readOnly = true)
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Product> getActiveProducts() {
        return productRepository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public List<Product> searchActiveProducts(String searchTerm) {
        if (searchTerm == null || searchTerm.isBlank()) {
            return getActiveProducts();
        }
        return productRepository.searchActiveProducts(searchTerm);
    }
}
