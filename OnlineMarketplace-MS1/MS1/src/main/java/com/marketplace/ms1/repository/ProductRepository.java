/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * ProductRepository.java
 * Reactive MongoDB repository for products. Spring Data generates each
 * query from the method name, and every method returns a Flux (many results).
 */
package com.marketplace.ms1.repository;

import com.marketplace.ms1.model.Category;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.model.ProductStatus;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

public interface ProductRepository extends ReactiveMongoRepository<Product, String> {

    // All products belonging to one seller
    Flux<Product> findBySellerId(String sellerId);

    // Products whose name contains the text, ignoring upper/lower case
    Flux<Product> findByNameContainingIgnoreCase(String name);

    // All products in one category
    Flux<Product> findByCategory(Category category);

    // Name search inside one category (used when both filters are given)
    Flux<Product> findByNameContainingIgnoreCaseAndCategory(String name, Category category);

    // Low-stock alert: products at or below a quantity that are still being sold
    Flux<Product> findByQuantityLessThanEqualAndStatusNot(Integer quantity, ProductStatus status);
}
