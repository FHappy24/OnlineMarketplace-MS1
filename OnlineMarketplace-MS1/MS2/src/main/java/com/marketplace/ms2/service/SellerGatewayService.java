package com.marketplace.ms2.service;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

@Service
public class SellerGatewayService {

    private final WebClient ms1WebClient;

    public SellerGatewayService(WebClient ms1WebClient) {
        this.ms1WebClient = ms1WebClient;
    }

    public Mono<ResponseEntity<byte[]>> getAllSellers(
            String authorization) {
        return forward(
            ms1WebClient.get().uri("/api/sellers"),
            authorization
        );
    }

    public Mono<ResponseEntity<byte[]>> getSellerById(
            String id, String authorization) {
        return forward(
            ms1WebClient.get().uri("/api/sellers/{id}", id),
            authorization
        );
    }

    public Mono<ResponseEntity<byte[]>> createSeller(
            String body, String authorization) {
        return forward(
            ms1WebClient.post()
                .uri("/api/sellers")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body),
            authorization
        );
    }

    public Mono<ResponseEntity<byte[]>> updateSeller(
            String id, String body, String authorization) {
        return forward(
            ms1WebClient.put()
                .uri("/api/sellers/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body),
            authorization
        );
    }

    public Mono<ResponseEntity<byte[]>> deleteSeller(
            String id, String authorization) {
        return forward(
            ms1WebClient.delete().uri("/api/sellers/{id}", id),
            authorization
        );
    }

    private Mono<ResponseEntity<byte[]>> forward(
            WebClient.RequestHeadersSpec<?> request,
            String authorization) {

        if (authorization == null || authorization.isBlank()) {
            return Mono.just(
                ResponseEntity.status(401).<byte[]>build()
            );
        }

        return request
            .header(HttpHeaders.AUTHORIZATION, authorization)
            .exchangeToMono(response -> {
                if (response.statusCode().is3xxRedirection()) {
                    return response.releaseBody()
                        .thenReturn(
                            ResponseEntity.status(401)
                                .<byte[]>build()
                        );
                }

                return response.toEntity(byte[].class)
                    .map(entity -> {
                        var result = ResponseEntity.status(
                            entity.getStatusCode());

                        if (entity.getHeaders().getContentType() != null) {
                            result.contentType(
                                entity.getHeaders().getContentType());
                        }

                        return result.body(entity.getBody());
                    });
            });
    }
}
