/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * ProductNotFoundException.java
 * Thrown when no product exists with the given ID. It extends
 * ResponseStatusException, so the team's GlobalExceptionHandler
 * returns 404 Not Found with {"error": "..."}.
 */
package com.marketplace.ms1.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class ProductNotFoundException extends ResponseStatusException {

    public ProductNotFoundException(String productId) {
        super(HttpStatus.NOT_FOUND, "Product not found with id: " + productId);
    }
}
