/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms2.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final WebClient ms1WebClient;

    public AuthController(WebClient ms1WebClient) {
        this.ms1WebClient = ms1WebClient;
    }

    // Verifies credentials through MS1.
    @GetMapping("/check")
    public Mono<ResponseEntity<Void>> checkAuthentication(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION,
                           required = false) String authorization) {

        if (authorization == null || authorization.isBlank()) {
            return Mono.just(ResponseEntity.status(401).build());
        }

        return ms1WebClient.get()
                .uri("/api/products")
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .exchangeToMono(response -> {
                    int status = response.statusCode().value();

                    if (response.statusCode().is3xxRedirection()) {
                        status = 401;
                    }

                    return response.releaseBody()
                            .thenReturn(ResponseEntity.status(status)
                                    .<Void>build());
                });
    }
}