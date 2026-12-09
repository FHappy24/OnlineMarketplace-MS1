/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.service.CustomerService;

import jakarta.validation.Valid;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // Retrieves all customers.
    @GetMapping
    public Flux<Customer> getAllCustomers() {
        return customerService.getAllCustomers();
    }

    // Retrieves an individual customer.
    @GetMapping("/{id}")
    public Mono<Customer> getCustomerById(
            @PathVariable String id) {

        return customerService.getCustomerById(id);
    }

    // Registers a new customer with validation.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Customer> createCustomer(
            @Valid @RequestBody Customer customer) {

        return customerService.createCustomer(customer);
    }

    // Updates an existing customer with validation.
    @PutMapping("/{id}")
    public Mono<Customer> updateCustomer(
            @PathVariable String id,
            @Valid @RequestBody Customer customer) {

        return customerService.updateCustomer(id, customer);
    }

    // Deletes a customer by ID.
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteCustomer(
            @PathVariable String id) {

        return customerService.deleteCustomer(id);
    }
}