/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms2.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.marketplace.ms2.service.CustomerGatewayService;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/customers")
public class CustomerGatewayController {

    private final CustomerGatewayService customerService;

    public CustomerGatewayController(
            CustomerGatewayService customerService) {

        this.customerService = customerService;
    }

    // Retrieves all customers through the gateway.
    @GetMapping
    public Mono<ResponseEntity<byte[]>> getAllCustomers(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION,
                           required = false) String authorization) {

        return customerService.getAllCustomers(authorization);
    }

    // Retrieves an individual customer.
    @GetMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> getCustomerById(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION,
                           required = false) String authorization) {

        return customerService.getCustomerById(id, authorization);
    }

    // Registers a new customer.
    @PostMapping
    public Mono<ResponseEntity<byte[]>> createCustomer(
            @RequestBody String body,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION,
                           required = false) String authorization) {

        return customerService.createCustomer(body, authorization);
    }

    // Updates an existing customer.
    @PutMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> updateCustomer(
            @PathVariable String id,
            @RequestBody String body,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION,
                           required = false) String authorization) {

        return customerService.updateCustomer(
            id, body, authorization);
    }

    // Deletes an existing customer.
    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> deleteCustomer(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION,
                           required = false) String authorization) {

        return customerService.deleteCustomer(id, authorization);
    }
}