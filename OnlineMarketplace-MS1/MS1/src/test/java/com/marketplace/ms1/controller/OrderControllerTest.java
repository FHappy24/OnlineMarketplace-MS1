/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderControllerTest.java
 * Tests the order REST endpoints with WebTestClient. Only the web layer
 * is loaded; OrderService is mocked, so no database is needed. Requests
 * are sent as a logged-in ADMIN with a CSRF token.
 */
package com.marketplace.ms1.controller;

import com.marketplace.ms1.exception.OrderNotFoundException;
import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderItem;
import com.marketplace.ms1.model.OrderStatus;
import com.marketplace.ms1.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.csrf;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockUser;

@WebFluxTest(controllers = OrderController.class)
class OrderControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private OrderService orderService;

    private Order order;

    /** Logs in as ADMIN and builds one sample order. */
    @BeforeEach
    void setUp() {
        webTestClient = webTestClient
                .mutateWith(mockUser().roles("ADMIN"))
                .mutateWith(csrf());

        order = new Order();
        order.setId("o1");
        order.setCustomerId("c1");
        order.setStatus(OrderStatus.PLACED);
        order.setTotalAmount(129.99);
        order.setOrderDate(LocalDateTime.of(2026, 12, 14, 10, 0));
        order.setShippingAddress("88 King Street");
        order.setItems(List.of(new OrderItem("p1", 1)));
    }

    @Test
    void getAll_returns200() {
        when(orderService.getAllOrders()).thenReturn(Flux.just(order));

        webTestClient.get().uri("/api/orders")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Order.class).hasSize(1);
    }

    @Test
    void getByCustomer_returns200() {
        when(orderService.getOrdersByCustomer("c1")).thenReturn(Flux.just(order));

        webTestClient.get().uri("/api/orders/customer/c1")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Order.class).hasSize(1);
    }

    @Test
    void getById_missing_returns404() {
        when(orderService.getOrderById("nope"))
                .thenReturn(Mono.error(new OrderNotFoundException("nope")));

        webTestClient.get().uri("/api/orders/nope")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Order not found with id: nope");
    }

    @Test
    void placeOrder_valid_returns201() {
        when(orderService.placeOrder(any(Order.class))).thenReturn(Mono.just(order));

        webTestClient.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(order)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.status").isEqualTo("PLACED")
                .jsonPath("$.totalAmount").isEqualTo(129.99);
    }

    @Test
    void placeOrder_missingCustomer_returns400() {
        webTestClient.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"items\":[{\"productId\":\"p1\",\"quantity\":1}]}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.customerId").isEqualTo("Customer ID is required");

        verify(orderService, never()).placeOrder(any());
    }

    @Test
    void placeOrder_zeroQuantity_returns400() {
        webTestClient.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"customerId\":\"c1\",\"items\":[{\"productId\":\"p1\",\"quantity\":0}]}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.['items[0].quantity']").isEqualTo("Quantity must be greater than 0");

        verify(orderService, never()).placeOrder(any());
    }

    @Test
    void updateStatus_returns200() {
        when(orderService.updateStatus("o1", OrderStatus.PROCESSING)).thenReturn(Mono.just(order));

        webTestClient.patch().uri("/api/orders/o1/status?status=PROCESSING")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void cancel_returns200() {
        order.setStatus(OrderStatus.CANCELLED);
        when(orderService.cancelOrder("o1")).thenReturn(Mono.just(order));

        webTestClient.post().uri("/api/orders/o1/cancel")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("CANCELLED");
    }
}
