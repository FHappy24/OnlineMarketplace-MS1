/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * ProductGatewayService.java
 * Calls MS1's product REST API through Eureka (lb://ms1) using the shared
 * WebClient. It forwards the caller's HTTP Basic login to MS1 and passes
 * MS1's status code and JSON body back unchanged, so React sees the same
 * errors MS1 sends (400 validation, 404 not found, 409 not enough stock).
 */

package com.marketplace.ms2.service;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

@Service
public class ProductGatewayService {

    private static final String PRODUCTS = "/api/products";

    private final WebClient ms1WebClient;

    public ProductGatewayService(WebClient ms1WebClient) {
        this.ms1WebClient = ms1WebClient;
    }

    // All products.
    public Mono<ResponseEntity<byte[]>> getAllProducts(String authorization) {
        return forward(ms1WebClient.get().uri(PRODUCTS), authorization);
    }

    // One product by ID.
    public Mono<ResponseEntity<byte[]>> getProductById(String id, String authorization) {
        return forward(ms1WebClient.get().uri(PRODUCTS + "/{id}", id), authorization);
    }

    // Every product one seller has listed.
    public Mono<ResponseEntity<byte[]>> getProductsBySeller(String sellerId, String authorization) {
        return forward(ms1WebClient.get().uri(PRODUCTS + "/seller/{sellerId}", sellerId), authorization);
    }

    // Search by name, category, or both. Empty values are left out.
    public Mono<ResponseEntity<byte[]>> searchProducts(String name, String category, String authorization) {
        return forward(ms1WebClient.get().uri(builder -> {
            builder.path(PRODUCTS + "/search");
            if (name != null && !name.isBlank()) {
                builder.queryParam("name", name);
            }
            if (category != null && !category.isBlank()) {
                builder.queryParam("category", category);
            }
            return builder.build();
        }), authorization);
    }

    // Low-stock alert (innovation feature): products at or below the threshold.
    public Mono<ResponseEntity<byte[]>> getLowStockProducts(Integer threshold, String authorization) {
        return forward(ms1WebClient.get().uri(builder -> {
            builder.path(PRODUCTS + "/low-stock");
            if (threshold != null) {
                builder.queryParam("threshold", threshold);
            }
            return builder.build();
        }), authorization);
    }

    // Creates a product.
    public Mono<ResponseEntity<byte[]>> createProduct(String body, String authorization) {
        return forward(ms1WebClient.post()
                .uri(PRODUCTS)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body), authorization);
    }

    // Updates every field of a product.
    public Mono<ResponseEntity<byte[]>> updateProduct(String id, String body, String authorization) {
        return forward(ms1WebClient.put()
                .uri(PRODUCTS + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body), authorization);
    }

    // Updates only the quantity (the status follows it in MS1).
    public Mono<ResponseEntity<byte[]>> updateQuantity(String id, int quantity, String authorization) {
        return forward(ms1WebClient.patch()
                .uri(builder -> builder.path(PRODUCTS + "/{id}/quantity")
                        .queryParam("quantity", quantity)
                        .build(id)), authorization);
    }

    // Updates only the status, e.g. DISCONTINUED.
    public Mono<ResponseEntity<byte[]>> updateStatus(String id, String status, String authorization) {
        return forward(ms1WebClient.patch()
                .uri(builder -> builder.path(PRODUCTS + "/{id}/status")
                        .queryParam("status", status)
                        .build(id)), authorization);
    }

    // Deletes a product.
    public Mono<ResponseEntity<byte[]>> deleteProduct(String id, String authorization) {
        return forward(ms1WebClient.delete().uri(PRODUCTS + "/{id}", id), authorization);
    }

    // Sends the login on to MS1 and returns MS1's response as it is.
    // Same approach as the team's CustomerGatewayService.
    private Mono<ResponseEntity<byte[]>> forward(WebClient.RequestHeadersSpec<?> request,
                                                 String authorization) {
        if (authorization == null || authorization.isBlank()) {
            return Mono.just(ResponseEntity.status(401).<byte[]>build());
        }

        return request
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .exchangeToMono(response -> {
                    // MS1 redirects to its login page when the login is wrong.
                    if (response.statusCode().is3xxRedirection()) {
                        return response.releaseBody()
                                .thenReturn(ResponseEntity.status(401).<byte[]>build());
                    }

                    return response.toEntity(byte[].class)
                            .map(entity -> {
                                var result = ResponseEntity.status(entity.getStatusCode());
                                if (entity.getHeaders().getContentType() != null) {
                                    result.contentType(entity.getHeaders().getContentType());
                                }
                                return result.body(entity.getBody());
                            });
                });
    }
}
