/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms1.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.repository.CustomerRepository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // Retrieves all registered customers.
    public Flux<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    // Retrieves a customer by ID or returns a 404 error.
    public Mono<Customer> getCustomerById(String id) {
        return customerRepository.findById(id)
                .switchIfEmpty(Mono.error(
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found with id: " + id
                    )
                ));
    }

    // Registers a new customer and checks for duplicate emails.
    public Mono<Customer> createCustomer(Customer customer) {

        customer.setId(null);

        return customerRepository
                .findByEmailIgnoreCase(customer.getEmail())
                .hasElement()
                .flatMap(exists -> {
                    if (exists) {
                        return Mono.error(
                            new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "A customer with this email already exists."
                            )
                        );
                    }

                    return customerRepository.save(customer);
                });
    }

    // Updates an existing customer's information.
    public Mono<Customer> updateCustomer(
            String id, Customer customer) {

        return getCustomerById(id)
                .flatMap(existingCustomer ->
                    customerRepository
                        .findByEmailIgnoreCase(customer.getEmail())
                        .filter(found ->
                            !found.getId().equals(id))
                        .hasElement()
                        .flatMap(exists -> {

                            if (exists) {
                                return Mono.error(
                                    new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Another customer already uses this email."
                                    )
                                );
                            }

                            existingCustomer.setFirstName(
                                customer.getFirstName());

                            existingCustomer.setLastName(
                                customer.getLastName());

                            existingCustomer.setEmail(
                                customer.getEmail());

                            existingCustomer.setPhone(
                                customer.getPhone());

                            existingCustomer.setShippingAddress(
                                customer.getShippingAddress());

                            existingCustomer.setCity(
                                customer.getCity());

                            existingCustomer.setCountry(
                                customer.getCountry());

                            return customerRepository.save(
                                existingCustomer);
                        })
                );
    }

    // Deletes an existing customer.
    public Mono<Void> deleteCustomer(String id) {
        return getCustomerById(id)
                .flatMap(customerRepository::delete);
    }
}