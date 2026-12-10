/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms2.service;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

@Service
public class CustomerGatewayService {

    private final WebClient ms1WebClient;

    public CustomerGatewayService(WebClient ms1WebClient) {
        this.ms1WebClient = ms1WebClient;
    }

    // Retrieves all customers from MS1.
    public Mono<ResponseEntity<byte[]>> getAllCustomers(
            String authorization) {

        return forward(
            ms1WebClient.get().uri("/api/customers"),
            authorization
        );
    }

    // Retrieves a customer by ID.
    public Mono<ResponseEntity<byte[]>> getCustomerById(
            String id, String authorization) {

        return forward(
            ms1WebClient.get().uri("/api/customers/{id}", id),
            authorization
        );
    }

    // Registers a new customer through MS1.
    public Mono<ResponseEntity<byte[]>> createCustomer(
            String body, String authorization) {

        return forward(
            ms1WebClient.post()
                .uri("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body),
            authorization
        );
    }

    // Updates customer information through MS1.
    public Mono<ResponseEntity<byte[]>> updateCustomer(
            String id, String body, String authorization) {

        return forward(
            ms1WebClient.put()
                .uri("/api/customers/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body),
            authorization
        );
    }

    // Deletes a customer through MS1.
    public Mono<ResponseEntity<byte[]>> deleteCustomer(
            String id, String authorization) {

        return forward(
            ms1WebClient.delete()
                .uri("/api/customers/{id}", id),
            authorization
        );
    }

    // Forwards authentication and preserves MS1 responses.
    private Mono<ResponseEntity<byte[]>> forward(
            WebClient.RequestHeadersSpec<?> request,
            String authorization) {

        if (authorization == null || authorization.isBlank()) {
            return Mono.just(
                ResponseEntity.status(401).<byte[]>build()
            );
        }

        return request
            .header(HttpHeaders.AUTHORIZATION, authorization)
            .exchangeToMono(response -> {

                if (response.statusCode().is3xxRedirection()) {
                    return response.releaseBody()
                        .thenReturn(
                            ResponseEntity.status(401)
                                .<byte[]>build()
                        );
                }

                return response.toEntity(byte[].class)
                    .map(entity -> {

                        var result = ResponseEntity.status(
                            entity.getStatusCode());

                        if (entity.getHeaders()
                                .getContentType() != null) {

                            result.contentType(
                                entity.getHeaders()
                                    .getContentType());
                        }

                        return result.body(entity.getBody());
                    });
            });
    }
}