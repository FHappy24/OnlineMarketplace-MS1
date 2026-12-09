/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms1.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.marketplace.ms1.model.Customer;

import reactor.core.publisher.Mono;

public interface CustomerRepository
        extends ReactiveMongoRepository<Customer, String> {

    // Finds a customer using their email address.
    Mono<Customer> findByEmailIgnoreCase(String email);
}