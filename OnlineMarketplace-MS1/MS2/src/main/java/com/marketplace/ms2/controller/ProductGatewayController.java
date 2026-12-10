/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * ProductGatewayController.java
 * Product endpoints in MS2 (the gateway). React calls these, and each one
 * is forwarded to MS1 through Eureka by ProductGatewayService.
 *
 *   GET    /api/products                          all products
 *   GET    /api/products/{id}                     one product
 *   GET    /api/products/seller/{sellerId}        products by seller
 *   GET    /api/products/search?name=&category=   search
 *   GET    /api/products/low-stock?threshold=5    low-stock alert
 *   POST   /api/products                          create
 *   PUT    /api/products/{id}                     update
 *   PATCH  /api/products/{id}/quantity?quantity=  change stock
 *   PATCH  /api/products/{id}/status?status=      change status
 *   DELETE /api/products/{id}                     delete
 */

package com.marketplace.ms2.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.marketplace.ms2.service.ProductGatewayService;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/products")
public class ProductGatewayController {

    private final ProductGatewayService productService;

    public ProductGatewayController(ProductGatewayService productService) {
        this.productService = productService;
    }

    @GetMapping
    public Mono<ResponseEntity<byte[]>> getAllProducts(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return productService.getAllProducts(authorization);
    }

    // Declared before /{id} so "search", "low-stock" and "seller" are not read as IDs.
    @GetMapping("/search")
    public Mono<ResponseEntity<byte[]>> searchProducts(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String category,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return productService.searchProducts(name, category, authorization);
    }

    @GetMapping("/low-stock")
    public Mono<ResponseEntity<byte[]>> getLowStockProducts(
            @RequestParam(required = false) Integer threshold,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return productService.getLowStockProducts(threshold, authorization);
    }

    @GetMapping("/seller/{sellerId}")
    public Mono<ResponseEntity<byte[]>> getProductsBySeller(
            @PathVariable String sellerId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return productService.getProductsBySeller(sellerId, authorization);
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> getProductById(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return productService.getProductById(id, authorization);
    }

    @PostMapping
    public Mono<ResponseEntity<byte[]>> createProduct(
            @RequestBody String body,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return productService.createProduct(body, authorization);
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> updateProduct(
            @PathVariable String id,
            @RequestBody String body,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return productService.updateProduct(id, body, authorization);
    }

    @PatchMapping("/{id}/quantity")
    public Mono<ResponseEntity<byte[]>> updateQuantity(
            @PathVariable String id,
            @RequestParam int quantity,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return productService.updateQuantity(id, quantity, authorization);
    }

    @PatchMapping("/{id}/status")
    public Mono<ResponseEntity<byte[]>> updateStatus(
            @PathVariable String id,
            @RequestParam String status,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return productService.updateStatus(id, status, authorization);
    }

    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> deleteProduct(
            @PathVariable String id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return productService.deleteProduct(id, authorization);
    }
}
