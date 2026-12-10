/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * ProductGatewayServiceTest.java
 * Unit tests for the MS2 product gateway. Instead of a running MS1, the
 * WebClient gets a fake exchange function that records each request and
 * returns a prepared response, so we can check what MS2 sends to MS1 and
 * what it hands back to React.
 */

package com.marketplace.ms2.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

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

class ProductGatewayServiceTest {

    private static final String AUTH = "Basic YWRtaW5AbWFya2V0LmNvbTphZG1pbjEyMw==";

    private final AtomicReference<ClientRequest> lastRequest = new AtomicReference<>();
    private ClientResponse nextResponse;
    private ProductGatewayService service;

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

        service = new ProductGatewayService(webClient);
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
    void getAllProducts_forwardsLoginAndReturnsMs1Body() {
        nextResponse = json(HttpStatus.OK, "[{\"name\":\"Running Shoes\"}]");

        StepVerifier.create(service.getAllProducts(AUTH))
                .assertNext(response -> {
                    assertEquals(200, response.getStatusCode().value());
                    assertEquals("[{\"name\":\"Running Shoes\"}]", text(response.getBody()));
                    assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
                })
                .verifyComplete();

        ClientRequest sent = lastRequest.get();
        assertEquals(HttpMethod.GET, sent.method());
        assertEquals("/api/products", sent.url().getPath());
        assertEquals(AUTH, sent.headers().getFirst(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void missingLogin_returns401WithoutCallingMs1() {
        StepVerifier.create(service.getAllProducts(null))
                .assertNext(response -> assertEquals(401, response.getStatusCode().value()))
                .verifyComplete();

        assertNull(lastRequest.get());
    }

    @Test
    void wrongLogin_ms1RedirectBecomes401() {
        nextResponse = ClientResponse.create(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, "/login")
                .build();

        StepVerifier.create(service.getProductById("p1", AUTH))
                .assertNext(response -> assertEquals(401, response.getStatusCode().value()))
                .verifyComplete();
    }

    @Test
    void productNotFound_404AndErrorMessagePassedThrough() {
        nextResponse = json(HttpStatus.NOT_FOUND, "{\"error\":\"Product not found with id: bad\"}");

        StepVerifier.create(service.getProductById("bad", AUTH))
                .assertNext(response -> {
                    assertEquals(404, response.getStatusCode().value());
                    assertEquals("{\"error\":\"Product not found with id: bad\"}", text(response.getBody()));
                })
                .verifyComplete();

        assertEquals("/api/products/bad", lastRequest.get().url().getPath());
    }

    @Test
    void search_sendsOnlyTheFiltersThatWereGiven() {
        StepVerifier.create(service.searchProducts("shoe", "SPORTS", AUTH))
                .expectNextCount(1)
                .verifyComplete();
        assertEquals("/api/products/search", lastRequest.get().url().getPath());
        assertEquals("name=shoe&category=SPORTS", lastRequest.get().url().getQuery());

        StepVerifier.create(service.searchProducts("", "BOOKS", AUTH))
                .expectNextCount(1)
                .verifyComplete();
        assertEquals("category=BOOKS", lastRequest.get().url().getQuery());
    }

    @Test
    void lowStock_passesThresholdOnlyWhenGiven() {
        StepVerifier.create(service.getLowStockProducts(3, AUTH))
                .expectNextCount(1)
                .verifyComplete();
        assertEquals("/api/products/low-stock", lastRequest.get().url().getPath());
        assertEquals("threshold=3", lastRequest.get().url().getQuery());

        StepVerifier.create(service.getLowStockProducts(null, AUTH))
                .expectNextCount(1)
                .verifyComplete();
        assertNull(lastRequest.get().url().getQuery());
    }

    @Test
    void getProductsBySeller_callsSellerPath() {
        StepVerifier.create(service.getProductsBySeller("s42", AUTH))
                .expectNextCount(1)
                .verifyComplete();
        assertEquals("/api/products/seller/s42", lastRequest.get().url().getPath());
    }

    @Test
    void createProduct_postsJsonAndReturns201() {
        nextResponse = json(HttpStatus.CREATED, "{\"id\":\"p9\"}");

        StepVerifier.create(service.createProduct("{\"name\":\"Lamp\"}", AUTH))
                .assertNext(response -> assertEquals(201, response.getStatusCode().value()))
                .verifyComplete();

        ClientRequest sent = lastRequest.get();
        assertEquals(HttpMethod.POST, sent.method());
        assertEquals("/api/products", sent.url().getPath());
        assertEquals(MediaType.APPLICATION_JSON, sent.headers().getContentType());
    }

    @Test
    void invalidProduct_400ValidationErrorsPassedThrough() {
        nextResponse = json(HttpStatus.BAD_REQUEST, "{\"price\":\"Price must be greater than 0\"}");

        StepVerifier.create(service.createProduct("{\"price\":0}", AUTH))
                .assertNext(response -> {
                    assertEquals(400, response.getStatusCode().value());
                    assertEquals("{\"price\":\"Price must be greater than 0\"}", text(response.getBody()));
                })
                .verifyComplete();
    }

    @Test
    void updateQuantity_patchesWithQuantityParam() {
        StepVerifier.create(service.updateQuantity("p1", 12, AUTH))
                .expectNextCount(1)
                .verifyComplete();

        ClientRequest sent = lastRequest.get();
        assertEquals(HttpMethod.PATCH, sent.method());
        assertEquals("/api/products/p1/quantity", sent.url().getPath());
        assertEquals("quantity=12", sent.url().getQuery());
    }

    @Test
    void updateStatus_patchesWithStatusParam() {
        StepVerifier.create(service.updateStatus("p1", "DISCONTINUED", AUTH))
                .expectNextCount(1)
                .verifyComplete();

        assertEquals("/api/products/p1/status", lastRequest.get().url().getPath());
        assertEquals("status=DISCONTINUED", lastRequest.get().url().getQuery());
    }

    @Test
    void deleteProduct_returns204() {
        nextResponse = ClientResponse.create(HttpStatus.NO_CONTENT).build();

        StepVerifier.create(service.deleteProduct("p1", AUTH))
                .assertNext(response -> assertEquals(204, response.getStatusCode().value()))
                .verifyComplete();

        assertEquals(HttpMethod.DELETE, lastRequest.get().method());
        assertEquals("/api/products/p1", lastRequest.get().url().getPath());
    }
}
