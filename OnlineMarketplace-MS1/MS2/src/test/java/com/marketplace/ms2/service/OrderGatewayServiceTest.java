/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderGatewayServiceTest.java
 * Unit tests for the MS2 order gateway. The WebClient uses a fake
 * exchange function, so we can check what MS2 sends to MS1 and what
 * it returns to React, including a 409 when stock is too low.
 */
package com.marketplace.ms2.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderGatewayServiceTest {

    private static final String AUTH = "Basic YWRtaW5AbWFya2V0LmNvbTphZG1pbjEyMw==";

    private final AtomicReference<ClientRequest> lastRequest = new AtomicReference<>();
    private ClientResponse nextResponse;
    private OrderGatewayService service;

    @BeforeEach
    void setUp() {
        lastRequest.set(null);
        nextResponse = json(HttpStatus.OK, "[]");

        WebClient webClient = WebClient.builder()
                .baseUrl("http://ms1")
                .exchangeFunction(request -> {
                    lastRequest.set(request);
                    return Mono.just(nextResponse);
                })
                .build();

        service = new OrderGatewayService(webClient);
    }

    private static ClientResponse json(HttpStatus status, String body) {
        return ClientResponse.create(status)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(body)
                .build();
    }

    private static String text(byte[] body) {
        return new String(body, StandardCharsets.UTF_8);
    }

    @Test
    void getAllOrders_forwardsLoginAndReturnsMs1Body() {
        nextResponse = json(HttpStatus.OK, "[{\"status\":\"PLACED\"}]");

        StepVerifier.create(service.getAllOrders(AUTH))
                .assertNext(response -> {
                    assertEquals(200, response.getStatusCode().value());
                    assertEquals("[{\"status\":\"PLACED\"}]", text(response.getBody()));
                })
                .verifyComplete();

        ClientRequest sent = lastRequest.get();
        assertEquals(HttpMethod.GET, sent.method());
        assertEquals("/api/orders", sent.url().getPath());
        assertEquals(AUTH, sent.headers().getFirst(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void getByCustomer_usesCustomerPath() {
        StepVerifier.create(service.getOrdersByCustomer("c1", AUTH))
                .assertNext(response -> assertEquals(200, response.getStatusCode().value()))
                .verifyComplete();

        assertEquals("/api/orders/customer/c1", lastRequest.get().url().getPath());
    }

    @Test
    void missingLogin_returns401WithoutCallingMs1() {
        StepVerifier.create(service.getAllOrders("  "))
                .assertNext(response -> assertEquals(401, response.getStatusCode().value()))
                .verifyComplete();

        assertNull(lastRequest.get());
    }

    @Test
    void placeOrder_forwardsBody() {
        nextResponse = json(HttpStatus.CREATED, "{\"id\":\"o1\"}");

        StepVerifier.create(service.placeOrder("{\"customerId\":\"c1\"}", AUTH))
                .assertNext(response -> assertEquals(201, response.getStatusCode().value()))
                .verifyComplete();

        assertEquals(HttpMethod.POST, lastRequest.get().method());
        assertEquals("/api/orders", lastRequest.get().url().getPath());
    }

    @Test
    void lowStock_passes409Through() {
        nextResponse = json(HttpStatus.CONFLICT, "{\"error\":\"Not enough stock\"}");

        StepVerifier.create(service.placeOrder("{}", AUTH))
                .assertNext(response -> {
                    assertEquals(409, response.getStatusCode().value());
                    assertEquals("{\"error\":\"Not enough stock\"}", text(response.getBody()));
                })
                .verifyComplete();
    }

    @Test
    void updateStatus_sendsStatusQuery() {
        StepVerifier.create(service.updateStatus("o1", "SHIPPED", AUTH))
                .assertNext(response -> assertEquals(200, response.getStatusCode().value()))
                .verifyComplete();

        ClientRequest sent = lastRequest.get();
        assertEquals(HttpMethod.PATCH, sent.method());
        assertEquals("/api/orders/o1/status", sent.url().getPath());
        assertTrue(sent.url().getQuery().contains("status=SHIPPED"));
    }

    @Test
    void cancel_postsToCancelPath() {
        StepVerifier.create(service.cancelOrder("o1", AUTH))
                .assertNext(response -> assertEquals(200, response.getStatusCode().value()))
                .verifyComplete();

        assertEquals(HttpMethod.POST, lastRequest.get().method());
        assertEquals("/api/orders/o1/cancel", lastRequest.get().url().getPath());
    }

    @Test
    void wrongLogin_ms1RedirectBecomes401() {
        nextResponse = ClientResponse.create(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, "/login")
                .build();

        StepVerifier.create(service.getOrderById("o1", AUTH))
                .assertNext(response -> assertEquals(401, response.getStatusCode().value()))
                .verifyComplete();
    }
}
