/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms1.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.repository.CustomerRepository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class CustomerServiceTest {

    private CustomerRepository customerRepository;
    private CustomerService customerService;
    private Customer customer;

    // Creates isolated test objects before each test.
    @BeforeEach
    void setUp() {

        customerRepository = mock(CustomerRepository.class);

        customerService =
                new CustomerService(customerRepository);

        customer = new Customer(
                "Alex",
                "Morgan",
                "alex@example.com",
                "416-555-0101",
                "123 Sample Street",
                "Toronto",
                "Canada"
        );

        customer.setId("customer-001");
    }

    // Test 1: Retrieve all customers.
    @Test
    void testGetAllCustomers() {

        when(customerRepository.findAll())
                .thenReturn(Flux.just(customer));

        StepVerifier.create(customerService.getAllCustomers())
                .expectNext(customer)
                .verifyComplete();

        verify(customerRepository).findAll();
    }

    // Test 2: Retrieve an existing customer by ID.
    @Test
    void testGetCustomerById() {

        when(customerRepository.findById("customer-001"))
                .thenReturn(Mono.just(customer));

        StepVerifier.create(
                customerService.getCustomerById("customer-001"))
                .expectNext(customer)
                .verifyComplete();
    }

    // Test 3: Return 404 when a customer does not exist.
    @Test
    void testCustomerNotFound() {

        when(customerRepository.findById("missing-id"))
                .thenReturn(Mono.empty());

        StepVerifier.create(
                customerService.getCustomerById("missing-id"))
                .expectErrorMatches(error ->
                    error instanceof ResponseStatusException
                    && ((ResponseStatusException) error)
                        .getStatusCode()
                        .equals(HttpStatus.NOT_FOUND))
                .verify();
    }

    // Test 4: Register a new customer successfully.
    @Test
    void testCreateCustomer() {

        when(customerRepository.findByEmailIgnoreCase(
                customer.getEmail()))
                .thenReturn(Mono.empty());

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(invocation -> {

                    Customer saved = invocation.getArgument(0);

                    assertNull(saved.getId());

                    saved.setId("generated-id");

                    return Mono.just(saved);
                });

        StepVerifier.create(
                customerService.createCustomer(customer))
                .assertNext(saved -> {
                    assertEquals("generated-id", saved.getId());
                    assertEquals("Alex", saved.getFirstName());
                    assertEquals(
                        "alex@example.com", saved.getEmail());
                })
                .verifyComplete();

        verify(customerRepository).save(customer);
    }

    // Test 5: Reject registration with a duplicate email.
    @Test
    void testCreateCustomerDuplicateEmail() {

        Customer existing = new Customer();
        existing.setId("existing-id");
        existing.setEmail("alex@example.com");

        when(customerRepository.findByEmailIgnoreCase(
                customer.getEmail()))
                .thenReturn(Mono.just(existing));

        StepVerifier.create(
                customerService.createCustomer(customer))
                .expectErrorMatches(error ->
                    error instanceof ResponseStatusException
                    && ((ResponseStatusException) error)
                        .getStatusCode()
                        .equals(HttpStatus.CONFLICT))
                .verify();

        verify(customerRepository, never())
                .save(any(Customer.class));
    }

    // Test 6: Update an existing customer's information.
    @Test
    void testUpdateCustomer() {

        Customer updated = new Customer(
                "Alex",
                "Morgan",
                "alex@example.com",
                "416-555-0101",
                "456 New Avenue",
                "Markham",
                "Canada"
        );

        when(customerRepository.findById("customer-001"))
                .thenReturn(Mono.just(customer));

        // Keeping the customer's own email is allowed.
        when(customerRepository.findByEmailIgnoreCase(
                updated.getEmail()))
                .thenReturn(Mono.just(customer));

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(invocation ->
                    Mono.just(invocation.getArgument(0)));

        StepVerifier.create(
                customerService.updateCustomer(
                        "customer-001", updated))
                .assertNext(saved -> {
                    assertEquals(
                        "customer-001", saved.getId());
                    assertEquals("Markham", saved.getCity());
                    assertEquals(
                        "456 New Avenue",
                        saved.getShippingAddress());
                })
                .verifyComplete();

        verify(customerRepository).save(customer);
    }

    // Test 7: Reject an email belonging to another customer.
    @Test
    void testUpdateCustomerDuplicateEmail() {

        Customer updated = new Customer();
        updated.setEmail("another@example.com");

        Customer another = new Customer();
        another.setId("customer-002");
        another.setEmail("another@example.com");

        when(customerRepository.findById("customer-001"))
                .thenReturn(Mono.just(customer));

        when(customerRepository.findByEmailIgnoreCase(
                updated.getEmail()))
                .thenReturn(Mono.just(another));

        StepVerifier.create(
                customerService.updateCustomer(
                        "customer-001", updated))
                .expectErrorMatches(error ->
                    error instanceof ResponseStatusException
                    && ((ResponseStatusException) error)
                        .getStatusCode()
                        .equals(HttpStatus.CONFLICT))
                .verify();

        verify(customerRepository, never())
                .save(any(Customer.class));
    }

    // Test 8: Delete an existing customer.
    @Test
    void testDeleteCustomer() {

        when(customerRepository.findById("customer-001"))
                .thenReturn(Mono.just(customer));

        when(customerRepository.delete(customer))
                .thenReturn(Mono.empty());

        StepVerifier.create(
                customerService.deleteCustomer("customer-001"))
                .verifyComplete();

        verify(customerRepository).delete(customer);
    }

    // Test 9: Reject deletion of a missing customer.
    @Test
    void testDeleteMissingCustomer() {

        when(customerRepository.findById("missing-id"))
                .thenReturn(Mono.empty());

        StepVerifier.create(
                customerService.deleteCustomer("missing-id"))
                .expectErrorMatches(error ->
                    error instanceof ResponseStatusException
                    && ((ResponseStatusException) error)
                        .getStatusCode()
                        .equals(HttpStatus.NOT_FOUND))
                .verify();

        verify(customerRepository, never())
                .delete(any(Customer.class));
    }

    // Test 10: Return an empty list when no customers exist.
    @Test
    void testGetAllCustomersEmpty() {

        when(customerRepository.findAll())
                .thenReturn(Flux.empty());

        StepVerifier.create(customerService.getAllCustomers())
                .verifyComplete();
    }

    // Test 11: Reject updating a nonexistent customer.
    @Test
    void testUpdateMissingCustomer() {

        when(customerRepository.findById("missing-id"))
                .thenReturn(Mono.empty());

        StepVerifier.create(
                customerService.updateCustomer(
                        "missing-id", customer))
                .expectErrorMatches(error ->
                    error instanceof ResponseStatusException
                    && ((ResponseStatusException) error)
                        .getStatusCode()
                        .equals(HttpStatus.NOT_FOUND))
                .verify();

        verify(customerRepository, never())
                .save(any(Customer.class));
    }
}