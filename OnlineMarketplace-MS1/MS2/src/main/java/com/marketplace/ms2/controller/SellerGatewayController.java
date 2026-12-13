
package com.marketplace.ms2.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.marketplace.ms2.service.SellerGatewayService;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/sellers")
public class SellerGatewayController {

    private final SellerGatewayService sellerGatewayService;

    public SellerGatewayController(
            SellerGatewayService sellerGatewayService) {
        this.sellerGatewayService = sellerGatewayService;
    }

    @GetMapping
    public Mono<ResponseEntity<byte[]>> getAllSellers(
            @RequestHeader(
                value = HttpHeaders.AUTHORIZATION,
                required = false
            ) String authorization) {

        return sellerGatewayService.getAllSellers(authorization);
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> getSellerById(
            @PathVariable String id,
            @RequestHeader(
                value = HttpHeaders.AUTHORIZATION,
                required = false
            ) String authorization) {

        return sellerGatewayService.getSellerById(id, authorization);
    }

    @PostMapping
    public Mono<ResponseEntity<byte[]>> createSeller(
            @RequestBody String body,
            @RequestHeader(
                value = HttpHeaders.AUTHORIZATION,
                required = false
            ) String authorization) {

        return sellerGatewayService.createSeller(body, authorization);
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> updateSeller(
            @PathVariable String id,
            @RequestBody String body,
            @RequestHeader(
                value = HttpHeaders.AUTHORIZATION,
                required = false
            ) String authorization) {

        return sellerGatewayService.updateSeller(
            id, body, authorization
        );
    }

    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> deleteSeller(
            @PathVariable String id,
            @RequestHeader(
                value = HttpHeaders.AUTHORIZATION,
                required = false
            ) String authorization) {

        return sellerGatewayService.deleteSeller(id, authorization);
    }
}
