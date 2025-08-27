package com.example.productmanagement.service.impl;

import com.example.productmanagement.model.Product;
import com.example.productmanagement.repository.ProductRepository;
import com.example.productmanagement.service.ProductService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    @Override
    @Transactional
    public Product save(Product product) {
        log.info("Saving new product: {}", product.getName());
        return productRepository.save(product);
    }

    @Override
    @Cacheable(value = "products", key = "#id")
    @CircuitBreaker(name = "productService", fallbackMethod = "findByIdFallback")
    @Retry(name = "productService")
    public Optional<Product> findById(Long id) {
        log.info("Finding product by id: {}", id);
        return productRepository.findById(id);
    }

    public Optional<Product> findByIdFallback(Long id, Exception e) {
        log.error("Fallback for findById. Error: {}", e.getMessage());
        return Optional.empty();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> findAll(Pageable pageable) {
        log.info("Finding all products with pagination");
        return productRepository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> findByNameContaining(String name, Pageable pageable) {
        log.info("Finding products containing name: {}", name);
        return productRepository.findByNameContainingIgnoreCase(name, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> findByPriceRange(BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        log.info("Finding products within price range: {} - {}", minPrice, maxPrice);
        return productRepository.findByPriceRange(minPrice, maxPrice, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> findByCategoryName(String categoryName, Pageable pageable) {
        log.info("Finding products by category: {}", categoryName);
        return productRepository.findByCategoryName(categoryName, pageable);
    }

    @Override
    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public void deleteById(Long id) {
        log.info("Deleting product with id: {}", id);
        productRepository.deleteById(id);
    }

    @Override
    @Transactional
    @CachePut(value = "products", key = "#id")
    public Product update(Long id, Product productDetails) {
        log.info("Updating product with id: {}", id);

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found with id: " + id));

        product.setName(productDetails.getName());
        product.setDescription(productDetails.getDescription());
        product.setPrice(productDetails.getPrice());
        product.setStockQuantity(productDetails.getStockQuantity());
        product.setCategories(productDetails.getCategories());

        return productRepository.save(product);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    @CachePut(value = "products", key = "#id")
    public boolean updateStock(Long id, int quantity) {
        log.info("Updating stock for product id: {} with quantity: {}", id, quantity);

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found with id: " + id));

        int currentStock = product.getStockQuantity();
        if (currentStock + quantity < 0) {
            log.warn("Insufficient stock for product id: {}", id);
            return false;
        }

        product.setStockQuantity(currentStock + quantity);
        productRepository.save(product);
        return true;
    }
}