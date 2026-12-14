/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderController.java
 * Reactive REST API for orders in Microservice 1.
 * Microservice 2 (the gateway) calls these endpoints with WebClient.
 *
 *   GET    /api/orders                         all orders
 *   GET    /api/orders/{id}                    one order
 *   GET    /api/orders/customer/{customerId}   one customer's history
 *   POST   /api/orders                         place an order (201 Created)
 *   PUT    /api/orders/{id}                    update address, or lines while Placed
 *   PATCH  /api/orders/{id}/status?status=     move along the status path
 *   POST   /api/orders/{id}/cancel             cancel and return the stock
 */
package com.marketplace.ms1.controller;

import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderStatus;
import com.marketplace.ms1.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** Returns every order, newest first. */
    @GetMapping
    public Flux<Order> getAllOrders() {
        return orderService.getAllOrders();
    }

    /** Returns one customer's order history. Declared before /{id}. */
    @GetMapping("/customer/{customerId}")
    public Flux<Order> getOrdersByCustomer(@PathVariable String customerId) {
        return orderService.getOrdersByCustomer(customerId);
    }

    /** Returns one order, or 404 if the ID does not exist. */
    @GetMapping("/{id}")
    public Mono<Order> getOrderById(@PathVariable String id) {
        return orderService.getOrderById(id);
    }

    /**
     * Places an order and returns 201 Created.
     * Missing fields return 400. Not enough stock returns 409.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Order> placeOrder(@Valid @RequestBody Order order) {
        return orderService.placeOrder(order);
    }

    /** Updates shipping details, and the lines while the order is still Placed. */
    @PutMapping("/{id}")
    public Mono<Order> updateOrder(@PathVariable String id, @RequestBody Order order) {
        return orderService.updateOrder(id, order);
    }

    /** Moves the status one allowed step, or 400 if the jump is not allowed. */
    @PatchMapping("/{id}/status")
    public Mono<Order> updateStatus(@PathVariable String id, @RequestParam OrderStatus status) {
        return orderService.updateStatus(id, status);
    }

    /** Cancels the order and returns the units to stock. */
    @PostMapping("/{id}/cancel")
    public Mono<Order> cancelOrder(@PathVariable String id) {
        return orderService.cancelOrder(id);
    }
}
