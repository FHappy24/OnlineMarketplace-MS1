/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * ProductController.java
 * Reactive REST API for products in Microservice 1.
 * Microservice 2 (the gateway) calls these endpoints with WebClient.
 * Errors are turned into JSON by the team's GlobalExceptionHandler.
 *
 *   GET    /api/products                          all products
 *   GET    /api/products/{id}                     one product
 *   GET    /api/products/seller/{sellerId}        products by seller
 *   GET    /api/products/search?name=&category=   search by name and/or category
 *   GET    /api/products/low-stock?threshold=5    low-stock alert
 *   POST   /api/products                          create (201 Created)
 *   PUT    /api/products/{id}                     full update
 *   PATCH  /api/products/{id}/quantity?quantity=  update quantity only
 *   PATCH  /api/products/{id}/status?status=      update status only
 *   DELETE /api/products/{id}                     delete (204 No Content)
 */
package com.marketplace.ms1.controller;

import com.marketplace.ms1.model.Category;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.model.ProductStatus;
import com.marketplace.ms1.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /** Returns every product. */
    @GetMapping
    public Flux<Product> getAllProducts() {
        return productService.getAllProducts();
    }

    /** Returns all products sold by one seller. */
    @GetMapping("/seller/{sellerId}")
    public Flux<Product> getProductsBySeller(@PathVariable String sellerId) {
        return productService.getProductsBySeller(sellerId);
    }

    /** Searches by name, category, or both. Both parameters are optional. */
    @GetMapping("/search")
    public Flux<Product> searchProducts(@RequestParam(required = false) String name,
                                        @RequestParam(required = false) Category category) {
        return productService.searchProducts(name, category);
    }

    /** Low-stock alert: products at or below the threshold (default 5). */
    @GetMapping("/low-stock")
    public Flux<Product> getLowStockProducts(
            @RequestParam(defaultValue = "" + ProductService.DEFAULT_LOW_STOCK_THRESHOLD) int threshold) {
        return productService.getLowStockProducts(threshold);
    }

    /** Returns one product, or 404 if the ID doesn't exist. */
    @GetMapping("/{id}")
    public Mono<Product> getProductById(@PathVariable String id) {
        return productService.getProductById(id);
    }

    /** Creates a product and returns 201 Created. Invalid input or unknown seller returns 400. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Product> createProduct(@Valid @RequestBody Product product) {
        return productService.createProduct(product);
    }

    /** Updates every field of a product. 404 if missing, 400 if invalid. */
    @PutMapping("/{id}")
    public Mono<Product> updateProduct(@PathVariable String id,
                                       @Valid @RequestBody Product product) {
        return productService.updateProduct(id, product);
    }

    /** Updates only the quantity; the status updates with it. */
    @PatchMapping("/{id}/quantity")
    public Mono<Product> updateQuantity(@PathVariable String id,
                                        @RequestParam int quantity) {
        return productService.updateQuantity(id, quantity);
    }

    /** Updates only the status, e.g. to mark a product DISCONTINUED. */
    @PatchMapping("/{id}/status")
    public Mono<Product> updateStatus(@PathVariable String id,
                                      @RequestParam ProductStatus status) {
        return productService.updateStatus(id, status);
    }

    /** Deletes a product and returns 204 No Content, or 404 if it doesn't exist. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteProduct(@PathVariable String id) {
        return productService.deleteProduct(id);
    }
}
