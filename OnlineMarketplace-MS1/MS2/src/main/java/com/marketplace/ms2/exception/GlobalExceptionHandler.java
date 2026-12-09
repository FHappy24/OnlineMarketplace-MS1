/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms2.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Handles connection failures when MS1 is unavailable.
    @ExceptionHandler(WebClientRequestException.class)
    public ResponseEntity<Map<String, String>> handleConnectionError(
            WebClientRequestException exception) {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                    "error", "Marketplace service is currently unavailable."
                ));
    }

    // Preserves HTTP errors returned by MS1.
    @ExceptionHandler(WebClientResponseException.class)
    public ResponseEntity<byte[]> handleResponseError(
            WebClientResponseException exception) {

        var response = ResponseEntity.status(exception.getStatusCode());

        if (exception.getHeaders().getContentType() != null) {
            response.contentType(
                    exception.getHeaders().getContentType());
        }

        return response.body(exception.getResponseBodyAsByteArray());
    }
}