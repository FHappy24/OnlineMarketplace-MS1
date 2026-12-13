
package com.marketplace.ms1.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.marketplace.ms1.model.Seller;
import com.marketplace.ms1.repository.SellerRepository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class SellerServiceTest {

    @Mock
    private SellerRepository sellerRepository;

    @InjectMocks
    private SellerService sellerService;

    private Seller seller;

    @BeforeEach
    void setUp() {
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
        when(sellerRepository.findAll())
            .thenReturn(Flux.just(seller));

        var result = sellerService.getAllSellers().collectList().block();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Sarah Ahmed", result.get(0).getName());

        verify(sellerRepository).findAll();
    }

    @Test
    void getSellerById_ShouldReturnSeller() {
        when(sellerRepository.findById("seller123"))
            .thenReturn(Mono.just(seller));

        Seller result = sellerService.getSellerById("seller123").block();

        assertNotNull(result);
        assertEquals("seller123", result.getId());
        assertEquals("Sarah Ahmed", result.getName());
    }

    @Test
    void getSellerById_ShouldReturnNotFoundWhenMissing() {
        when(sellerRepository.findById("unknown"))
            .thenReturn(Mono.empty());

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> sellerService.getSellerById("unknown").block()
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void getSellerByEmail_ShouldReturnSeller() {
        when(sellerRepository.findByEmail("sarah.test@example.com"))
            .thenReturn(Mono.just(seller));

        Seller result = sellerService
            .getSellerByEmail("sarah.test@example.com").block();

        assertNotNull(result);
        assertEquals("sarah.test@example.com", result.getEmail());
    }

    @Test
    void createSeller_ShouldSaveNewSeller() {
        Seller newSeller = new Seller(
            "New Seller",
            "New Store",
            "new@example.com",
            "4165556789",
            "Toronto"
        );

        when(sellerRepository.findByEmail("new@example.com"))
            .thenReturn(Mono.empty());

        when(sellerRepository.save(any(Seller.class)))
            .thenAnswer(invocation ->
                Mono.just(invocation.getArgument(0)));

        Seller result = sellerService.createSeller(newSeller).block();

        assertNotNull(result);
        assertEquals("New Seller", result.getName());

        verify(sellerRepository).save(newSeller);
    }

    @Test
    void createSeller_ShouldRejectDuplicateEmail() {
        when(sellerRepository.findByEmail("sarah.test@example.com"))
            .thenReturn(Mono.just(seller));

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> sellerService.createSeller(seller).block()
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(sellerRepository, never()).save(any(Seller.class));
    }

    @Test
    void updateSeller_ShouldUpdateExistingSeller() {
        Seller updatedSeller = new Seller(
            "Sarah Updated",
            "Updated Store",
            "sarah.test@example.com",
            "4165559999",
            "Mississauga"
        );

        when(sellerRepository.findById("seller123"))
            .thenReturn(Mono.just(seller));

        when(sellerRepository.findByEmail("sarah.test@example.com"))
            .thenReturn(Mono.just(seller));

        when(sellerRepository.save(any(Seller.class)))
            .thenAnswer(invocation ->
                Mono.just(invocation.getArgument(0)));

        Seller result = sellerService
            .updateSeller("seller123", updatedSeller).block();

        assertNotNull(result);
        assertEquals("Sarah Updated", result.getName());
        assertEquals("Updated Store", result.getBusinessName());
        assertEquals("4165559999", result.getPhone());
        assertEquals("Mississauga", result.getBusinessAddress());
    }

    @Test
    void updateSeller_ShouldRejectAnotherSellersEmail() {
        Seller anotherSeller = new Seller(
            "Michael Brown",
            "Michael Store",
            "michael@example.com",
            "4165552222",
            "Toronto"
        );
        anotherSeller.setId("seller456");

        Seller update = new Seller(
            "Sarah Updated",
            "Sarah Store",
            "michael@example.com",
            "4165559999",
            "Toronto"
        );

        when(sellerRepository.findById("seller123"))
            .thenReturn(Mono.just(seller));

        when(sellerRepository.findByEmail("michael@example.com"))
            .thenReturn(Mono.just(anotherSeller));

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> sellerService.updateSeller("seller123", update).block()
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void deleteSeller_ShouldDeleteExistingSeller() {
        when(sellerRepository.findById("seller123"))
            .thenReturn(Mono.just(seller));

        when(sellerRepository.delete(seller))
            .thenReturn(Mono.empty());

        assertDoesNotThrow(
            () -> sellerService.deleteSeller("seller123").block()
        );

        verify(sellerRepository).delete(seller);
    }
}
