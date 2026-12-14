/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderRepository.java
 * Reactive MongoDB repository for orders. Spring Data builds
 * findByCustomerId from the method name. Methods return Mono or Flux.
 */
package com.marketplace.ms1.repository;

import com.marketplace.ms1.model.Order;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

public interface OrderRepository extends ReactiveMongoRepository<Order, String> {

    /** Every order placed by one customer, used for order history. */
    Flux<Order> findByCustomerId(String customerId);
}
