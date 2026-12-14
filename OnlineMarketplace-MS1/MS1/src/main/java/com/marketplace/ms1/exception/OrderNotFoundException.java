/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderNotFoundException.java
 * Thrown when no order exists with the given ID. It extends
 * ResponseStatusException, so GlobalExceptionHandler returns
 * 404 with {"error": "..."}.
 */
package com.marketplace.ms1.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class OrderNotFoundException extends ResponseStatusException {

    public OrderNotFoundException(String orderId) {
        super(HttpStatus.NOT_FOUND, "Order not found with id: " + orderId);
    }
}
