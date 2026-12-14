/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderGatewayService.java
 * Calls MS1's order REST API through Eureka (lb://ms1) using the shared
 * WebClient. It forwards the caller's HTTP Basic login and passes MS1's
 * status code and JSON body back unchanged, including 400 for a bad
 * status change and 409 when there is not enough stock.
 */
package com.marketplace.ms2.service;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
public class OrderGatewayService {

    private static final String ORDERS = "/api/orders";

    private final WebClient ms1WebClient;

    public OrderGatewayService(WebClient ms1WebClient) {
        this.ms1WebClient = ms1WebClient;
    }

    /** All orders. */
    public Mono<ResponseEntity<byte[]>> getAllOrders(String authorization) {
        return forward(ms1WebClient.get().uri(ORDERS), authorization);
    }

    /** One order by ID. */
    public Mono<ResponseEntity<byte[]>> getOrderById(String id, String authorization) {
        return forward(ms1WebClient.get().uri(ORDERS + "/{id}", id), authorization);
    }

    /** One customer's order history. */
    public Mono<ResponseEntity<byte[]>> getOrdersByCustomer(String customerId, String authorization) {
        return forward(ms1WebClient.get().uri(ORDERS + "/customer/{customerId}", customerId), authorization);
    }

    /** Places an order. MS1 calculates the total and checks stock. */
    public Mono<ResponseEntity<byte[]>> placeOrder(String body, String authorization) {
        return forward(ms1WebClient.post()
                .uri(ORDERS)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body), authorization);
    }

    /** Updates the shipping address, or the lines while the order is Placed. */
    public Mono<ResponseEntity<byte[]>> updateOrder(String id, String body, String authorization) {
        return forward(ms1WebClient.put()
                .uri(ORDERS + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body), authorization);
    }

    /** Moves the status. MS1 rejects a jump that skips a step. */
    public Mono<ResponseEntity<byte[]>> updateStatus(String id, String status, String authorization) {
        return forward(ms1WebClient.patch()
                .uri(builder -> builder.path(ORDERS + "/{id}/status")
                        .queryParam("status", status)
                        .build(id)), authorization);
    }

    /** Cancels the order. MS1 puts the stock back. */
    public Mono<ResponseEntity<byte[]>> cancelOrder(String id, String authorization) {
        return forward(ms1WebClient.post().uri(ORDERS + "/{id}/cancel", id), authorization);
    }

    /**
     * Sends the login on to MS1 and returns MS1's response as it is.
     * Same approach as ProductGatewayService.
     */
    private Mono<ResponseEntity<byte[]>> forward(WebClient.RequestHeadersSpec<?> request,
                                                 String authorization) {
        if (authorization == null || authorization.isBlank()) {
            return Mono.just(ResponseEntity.status(401).<byte[]>build());
        }

        return request
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .exchangeToMono(response -> {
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
