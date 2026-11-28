
package com.marketplace.ms1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.marketplace.ms1.model.Seller;
import com.marketplace.ms1.service.SellerService;

import jakarta.validation.Valid;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/sellers")
public class SellerController {

    private final SellerService sellerService;

    public SellerController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    // Get all sellers
    @GetMapping
    public Flux<Seller> getAllSellers() {
        return sellerService.getAllSellers();
    }

    // Get seller by ID
    @GetMapping("/{id}")
    public Mono<Seller> getSellerById(@PathVariable String id) {
        return sellerService.getSellerById(id);
    }

    // Create seller with validation
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Seller> createSeller(@Valid @RequestBody Seller seller) {
        return sellerService.createSeller(seller);
    }

    // Update seller with validation
    @PutMapping("/{id}")
    public Mono<Seller> updateSeller(
            @PathVariable String id,
            @Valid @RequestBody Seller seller) {

        return sellerService.updateSeller(id, seller);
    }

    // Delete seller
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteSeller(@PathVariable String id) {
        return sellerService.deleteSeller(id);
    }
}
