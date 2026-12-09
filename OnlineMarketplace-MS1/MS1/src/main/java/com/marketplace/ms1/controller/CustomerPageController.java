/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms1.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.service.CustomerService;

import jakarta.validation.Valid;
import reactor.core.publisher.Mono;

@Controller
@RequestMapping("/customers")
public class CustomerPageController {

    private final CustomerService customerService;

    public CustomerPageController(
            CustomerService customerService) {
        this.customerService = customerService;
    }

    // Displays all registered customers.
    @GetMapping
    public Mono<String> showCustomers(Model model) {

        return customerService.getAllCustomers()
                .collectList()
                .map(customers -> {
                    model.addAttribute("customers", customers);
                    return "customers";
                });
    }

    // Displays the customer registration form.
    @GetMapping("/new")
    public String showNewCustomerForm(Model model) {

        model.addAttribute("customer", new Customer());
        return "customer-form";
    }

    // Displays an individual customer's details.
    @GetMapping("/{id}")
    public Mono<String> showCustomerDetails(
            @PathVariable String id,
            @RequestParam(defaultValue = "false") boolean saved,
            Model model) {

        return customerService.getCustomerById(id)
                .map(customer -> {
                    model.addAttribute("customer", customer);

                    if (saved) {
                        model.addAttribute("successMessage",
                                "Customer saved successfully.");
                    }

                    return "customer-details";
                });
    }

    // Displays the form for editing a customer.
    @GetMapping("/edit/{id}")
    public Mono<String> showEditCustomerForm(
            @PathVariable String id, Model model) {

        return customerService.getCustomerById(id)
                .map(customer -> {
                    model.addAttribute("customer", customer);
                    return "customer-form";
                });
    }

    // Registers or updates a customer with validation.
    @PostMapping("/save")
    public Mono<String> saveCustomer(
            @Valid @ModelAttribute("customer") Customer customer,
            BindingResult bindingResult,
            Model model) {

        if (bindingResult.hasErrors()) {
            return Mono.just("customer-form");
        }

        Mono<Customer> saved =
                StringUtils.hasText(customer.getId())
                ? customerService.updateCustomer(
                        customer.getId(), customer)
                : customerService.createCustomer(customer);

        return saved
                .map(c -> "redirect:/customers/"
                        + c.getId() + "?saved=true")
                .onErrorResume(ResponseStatusException.class,
                        error -> {
                            model.addAttribute("errorMessage",
                                    error.getReason());
                            return Mono.just("customer-form");
                        });
    }
}