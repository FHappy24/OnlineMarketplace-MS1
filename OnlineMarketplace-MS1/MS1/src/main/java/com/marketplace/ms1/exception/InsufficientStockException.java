/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * InsufficientStockException.java
 * Thrown when an order asks for more units than are in stock, or the
 * product is discontinued. The GlobalExceptionHandler returns 409 Conflict.
 */
package com.marketplace.ms1.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class InsufficientStockException extends ResponseStatusException {

    public InsufficientStockException(String productName, int requested, int available) {
        super(HttpStatus.CONFLICT, "Not enough stock for '" + productName
                + "': requested " + requested + ", available " + available);
    }

    public InsufficientStockException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
