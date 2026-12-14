/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderGatewayController.java
 * Order endpoints in MS2 (the gateway). React calls these, and each one
 * is forwarded to MS1 through Eureka by OrderGatewayService.
 *
 *   GET    /api/orders                         all orders
 *   GET    /api/orders/{id}                    one order
 *   GET    /api/orders/customer/{customerId}   history for one customer
 *   POST   /api/orders                         place an order
 *   PUT    /api/orders/{id}                    update
 *   PATCH  /api/orders/{id}/status?status=     change status
 *   POST   /api/orders/{id}/cancel             cancel
 */
package com.marketplace.ms2.controller;

import com.marketplace.ms2.service.OrderGatewayService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/orders")
public class OrderGatewayController {

    private final OrderGatewayService orderService;

    public OrderGatewayController(OrderGatewayService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public Mono<ResponseEntity<byte[]>> getAllOrders(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.getAllOrders(authorization);
    }

    // Declared before /{id} so "customer" is not read as an order ID.
    @GetMapping("/customer/{customerId}")
    public Mono<ResponseEntity<byte[]>> getOrdersByCustomer(
            @PathVariable String customerId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.getOrdersByCustomer(customerId, authorization);
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> getOrderById(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.getOrderById(id, authorization);
    }

    @PostMapping
    public Mono<ResponseEntity<byte[]>> placeOrder(
            @RequestBody String body,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.placeOrder(body, authorization);
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> updateOrder(
            @PathVariable String id,
            @RequestBody String body,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.updateOrder(id, body, authorization);
    }

    @PatchMapping("/{id}/status")
    public Mono<ResponseEntity<byte[]>> updateStatus(
            @PathVariable String id,
            @RequestParam String status,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.updateStatus(id, status, authorization);
    }

    @PostMapping("/{id}/cancel")
    public Mono<ResponseEntity<byte[]>> cancelOrder(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return orderService.cancelOrder(id, authorization);
    }
}
