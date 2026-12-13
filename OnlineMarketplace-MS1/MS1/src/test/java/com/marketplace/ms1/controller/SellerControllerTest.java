
package com.marketplace.ms1.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.reactive.server.WebTestClient.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import com.marketplace.ms1.model.Seller;
import com.marketplace.ms1.service.SellerService;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class SellerControllerTest {

    @Mock
    private SellerService sellerService;

    @InjectMocks
    private SellerController sellerController;

    private WebTestClient webTestClient;
    private Seller seller;

    @BeforeEach
    void setUp() {
        webTestClient = WebTestClient
                .bindToController(sellerController)
                .build();

        seller = new Seller(
                "Sarah Ahmed",
                "Sarah Store",
                "sarah.test@example.com",
                "4165551234",
                "Toronto, Ontario"
        );
        seller.setId("seller123");
    }

    @Test
    void getAllSellers_ShouldReturnAllSellers() {
        when(sellerService.getAllSellers())
                .thenReturn(Flux.just(seller));

        webTestClient.get()
                .uri("/api/sellers")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].name").isEqualTo("Sarah Ahmed")
                .jsonPath("$[0].email").isEqualTo("sarah.test@example.com");

        verify(sellerService).getAllSellers();
    }

    @Test
    void getSellerById_ShouldReturnSeller() {
        when(sellerService.getSellerById("seller123"))
                .thenReturn(Mono.just(seller));

        webTestClient.get()
                .uri("/api/sellers/seller123")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo("seller123")
                .jsonPath("$.name").isEqualTo("Sarah Ahmed");

        verify(sellerService).getSellerById("seller123");
    }

    @Test
    void createSeller_ShouldReturnCreatedSeller() {
        when(sellerService.createSeller(any(Seller.class)))
                .thenAnswer(invocation ->
                        Mono.just(invocation.getArgument(0)));

        String requestBody = """
                {
                    "name": "New Seller",
                    "businessName": "New Store",
                    "email": "new@example.com",
                    "phone": "4165556789",
                    "businessAddress": "Toronto, Ontario",
                    "status": "Active"
                }
                """;

        webTestClient.post()
                .uri("/api/sellers")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.name").isEqualTo("New Seller")
                .jsonPath("$.email").isEqualTo("new@example.com");

        verify(sellerService).createSeller(any(Seller.class));
    }

    @Test
    void updateSeller_ShouldReturnUpdatedSeller() {
        when(sellerService.updateSeller(eq("seller123"), any(Seller.class)))
                .thenAnswer(invocation ->
                        Mono.just(invocation.getArgument(1)));

        String requestBody = """
                {
                    "name": "Sarah Updated",
                    "businessName": "Updated Store",
                    "email": "sarah.test@example.com",
                    "phone": "4165559999",
                    "businessAddress": "Mississauga",
                    "status": "Active"
                }
                """;

        webTestClient.put()
                .uri("/api/sellers/seller123")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Sarah Updated")
                .jsonPath("$.businessName").isEqualTo("Updated Store");

        verify(sellerService).updateSeller(eq("seller123"), any(Seller.class));
    }

    @Test
    void deleteSeller_ShouldReturnNoContent() {
        when(sellerService.deleteSeller("seller123"))
                .thenReturn(Mono.empty());

        webTestClient.delete()
                .uri("/api/sellers/seller123")
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();

        verify(sellerService).deleteSeller("seller123");
    }
}
