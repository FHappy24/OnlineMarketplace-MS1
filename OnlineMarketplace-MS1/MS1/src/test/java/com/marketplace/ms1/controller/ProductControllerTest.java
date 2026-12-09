/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * ProductControllerTest.java
 * Tests the Product REST endpoints with WebTestClient. Only the web layer
 * is loaded (plus the team's GlobalExceptionHandler); ProductService is
 * mocked, so no database is needed. Requests are sent as a logged-in
 * ADMIN with a CSRF token, because MS1 uses Spring Security.
 */
package com.marketplace.ms1.controller;

import com.marketplace.ms1.exception.ProductNotFoundException;
import com.marketplace.ms1.model.Category;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.model.ProductStatus;
import com.marketplace.ms1.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.csrf;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockUser;

@WebFluxTest(controllers = ProductController.class)
class ProductControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ProductService productService;

    private Product laptop;

    /** Logs in as ADMIN, adds a CSRF token, and creates a fresh sample product. */
    @BeforeEach
    void setUp() {
        webTestClient = webTestClient
                .mutateWith(mockUser().roles("ADMIN"))
                .mutateWith(csrf());

        laptop = new Product("Laptop", "14-inch laptop", Category.ELECTRONICS,
                999.99, 10, null, "seller1");
        laptop.setId("p1");
        laptop.setStatus(ProductStatus.AVAILABLE);
    }

    @Test
    void getAll_returns200AndList() {
        when(productService.getAllProducts()).thenReturn(Flux.just(laptop));

        webTestClient.get().uri("/api/products")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Product.class).hasSize(1);
    }

    @Test
    void getById_found_returns200() {
        when(productService.getProductById("p1")).thenReturn(Mono.just(laptop));

        webTestClient.get().uri("/api/products/p1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Laptop")
                .jsonPath("$.status").isEqualTo("AVAILABLE");
    }

    @Test
    void getById_missing_returns404WithErrorMessage() {
        when(productService.getProductById("nope"))
                .thenReturn(Mono.error(new ProductNotFoundException("nope")));

        webTestClient.get().uri("/api/products/nope")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Product not found with id: nope");
    }

    @Test
    void search_byCategory_returns200() {
        when(productService.searchProducts(null, Category.ELECTRONICS)).thenReturn(Flux.just(laptop));

        webTestClient.get().uri("/api/products/search?category=ELECTRONICS")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Product.class).hasSize(1);
    }

    @Test
    void getBySeller_returns200() {
        when(productService.getProductsBySeller("seller1")).thenReturn(Flux.just(laptop));

        webTestClient.get().uri("/api/products/seller/seller1")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Product.class).hasSize(1);
    }

    @Test
    void lowStock_defaultThreshold_returns200() {
        when(productService.getLowStockProducts(5)).thenReturn(Flux.just(laptop));

        webTestClient.get().uri("/api/products/low-stock")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Product.class).hasSize(1);
    }

    @Test
    void create_valid_returns201() {
        when(productService.createProduct(any(Product.class))).thenReturn(Mono.just(laptop));

        webTestClient.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(laptop)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo("p1");
    }

    @Test
    void create_negativePrice_returns400WithFieldError() {
        Product bad = new Product("Laptop", "14-inch laptop", Category.ELECTRONICS,
                -5.0, 10, null, "seller1");

        webTestClient.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(bad)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.price").isEqualTo("Price must be greater than 0");
        verify(productService, never()).createProduct(any());
    }

    @Test
    void create_missingName_returns400() {
        Product bad = new Product("", "14-inch laptop", Category.ELECTRONICS,
                999.99, 10, null, "seller1");

        webTestClient.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(bad)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.name").exists();
    }

    @Test
    void update_valid_returns200() {
        when(productService.updateProduct(eq("p1"), any(Product.class))).thenReturn(Mono.just(laptop));

        webTestClient.put().uri("/api/products/p1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(laptop)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void updateQuantity_returns200() {
        when(productService.updateQuantity("p1", 3)).thenReturn(Mono.just(laptop));

        webTestClient.patch().uri("/api/products/p1/quantity?quantity=3")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void updateStatus_returns200() {
        when(productService.updateStatus("p1", ProductStatus.DISCONTINUED)).thenReturn(Mono.just(laptop));

        webTestClient.patch().uri("/api/products/p1/status?status=DISCONTINUED")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void delete_existing_returns204() {
        when(productService.deleteProduct("p1")).thenReturn(Mono.empty());

        webTestClient.delete().uri("/api/products/p1")
                .exchange()
                .expectStatus().isNoContent();
    }

    @Test
    void delete_missing_returns404() {
        when(productService.deleteProduct("nope"))
                .thenReturn(Mono.error(new ProductNotFoundException("nope")));

        webTestClient.delete().uri("/api/products/nope")
                .exchange()
                .expectStatus().isNotFound();
    }
}
