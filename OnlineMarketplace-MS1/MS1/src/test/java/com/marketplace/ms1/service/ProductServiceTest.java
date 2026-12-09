/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * ProductServiceTest.java
 * Unit tests for ProductService. The repository is mocked with Mockito,
 * (and so is SellerService), so no database is needed. StepVerifier checks what each Mono/Flux emits.
 */
package com.marketplace.ms1.service;

import com.marketplace.ms1.exception.InsufficientStockException;
import com.marketplace.ms1.exception.ProductNotFoundException;
import com.marketplace.ms1.model.Category;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.model.ProductStatus;
import com.marketplace.ms1.model.Seller;
import com.marketplace.ms1.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private SellerService sellerService;

    @InjectMocks
    private ProductService productService;

    private Product laptop;

    /** Creates a fresh sample product before each test. */
    @BeforeEach
    void setUp() {
        laptop = new Product("Laptop", "14-inch laptop", Category.ELECTRONICS,
                999.99, 10, null, "seller1");
        laptop.setId("p1");
        laptop.setStatus(ProductStatus.AVAILABLE);
    }

    /** Makes repository.save() return whatever product it was given. */
    private void saveReturnsArgument() {
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
    }

    /** Makes sellerService say that seller1 exists. */
    private void sellerExists() {
        Seller seller = new Seller("Sarah", "Sarah's Shop", "sarah@gmail.com", "4165551234", "1 Main St");
        seller.setId("seller1");
        when(sellerService.getSellerById("seller1")).thenReturn(Mono.just(seller));
    }

    @Test
    void getAllProducts_returnsEveryProduct() {
        Product book = new Product("Novel", "Paperback", Category.BOOKS, 15.0, 5, null, "seller2");
        when(productRepository.findAll()).thenReturn(Flux.just(laptop, book));

        StepVerifier.create(productService.getAllProducts())
                .expectNext(laptop)
                .expectNext(book)
                .verifyComplete();
    }

    @Test
    void getProductById_found_returnsProduct() {
        when(productRepository.findById("p1")).thenReturn(Mono.just(laptop));

        StepVerifier.create(productService.getProductById("p1"))
                .expectNext(laptop)
                .verifyComplete();
    }

    @Test
    void getProductById_missing_throwsNotFound() {
        when(productRepository.findById("nope")).thenReturn(Mono.empty());

        StepVerifier.create(productService.getProductById("nope"))
                .expectError(ProductNotFoundException.class)
                .verify();
    }

    @Test
    void searchProducts_nameOnly_usesNameQuery() {
        when(productRepository.findByNameContainingIgnoreCase("lap")).thenReturn(Flux.just(laptop));

        StepVerifier.create(productService.searchProducts("lap", null))
                .expectNext(laptop)
                .verifyComplete();
    }

    @Test
    void searchProducts_categoryOnly_usesCategoryQuery() {
        when(productRepository.findByCategory(Category.ELECTRONICS)).thenReturn(Flux.just(laptop));

        StepVerifier.create(productService.searchProducts(null, Category.ELECTRONICS))
                .expectNext(laptop)
                .verifyComplete();
    }

    @Test
    void createProduct_withZeroQuantity_setsOutOfStock() {
        sellerExists();
        saveReturnsArgument();
        Product empty = new Product("Lamp", "Desk lamp", Category.HOME, 25.0, 0, null, "seller1");

        StepVerifier.create(productService.createProduct(empty))
                .expectNextMatches(p -> p.getStatus() == ProductStatus.OUT_OF_STOCK)
                .verifyComplete();
    }

    @Test
    void createProduct_unknownSeller_returns400AndDoesNotSave() {
        when(sellerService.getSellerById("ghost")).thenReturn(Mono.error(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller not found")));
        Product orphan = new Product("Lamp", "Desk lamp", Category.HOME, 25.0, 3, null, "ghost");

        StepVerifier.create(productService.createProduct(orphan))
                .expectErrorMatches(e -> e instanceof ResponseStatusException rse
                        && rse.getStatusCode() == HttpStatus.BAD_REQUEST)
                .verify();
        verify(productRepository, never()).save(any());
    }

    @Test
    void updateProduct_changesFields() {
        when(productRepository.findById("p1")).thenReturn(Mono.just(laptop));
        sellerExists();
        saveReturnsArgument();
        Product changes = new Product("Laptop Pro", "16-inch laptop", Category.ELECTRONICS,
                1299.99, 4, null, "seller1");

        StepVerifier.create(productService.updateProduct("p1", changes))
                .expectNextMatches(p -> p.getName().equals("Laptop Pro")
                        && p.getPrice() == 1299.99
                        && p.getQuantity() == 4)
                .verifyComplete();
    }

    @Test
    void updateStatus_availableWithZeroQuantity_isRejected() {
        laptop.setQuantity(0);
        when(productRepository.findById("p1")).thenReturn(Mono.just(laptop));

        StepVerifier.create(productService.updateStatus("p1", ProductStatus.AVAILABLE))
                .expectErrorMatches(e -> e instanceof ResponseStatusException rse
                        && rse.getStatusCode() == HttpStatus.BAD_REQUEST)
                .verify();
        verify(productRepository, never()).save(any());
    }

    @Test
    void deleteProduct_existing_deletes() {
        when(productRepository.findById("p1")).thenReturn(Mono.just(laptop));
        when(productRepository.delete(laptop)).thenReturn(Mono.empty());

        StepVerifier.create(productService.deleteProduct("p1"))
                .verifyComplete();
        verify(productRepository).delete(laptop);
    }

    @Test
    void deleteProduct_missing_throwsNotFound() {
        when(productRepository.findById("nope")).thenReturn(Mono.empty());

        StepVerifier.create(productService.deleteProduct("nope"))
                .expectError(ProductNotFoundException.class)
                .verify();
    }

    @Test
    void getLowStockProducts_usesThresholdAndSkipsDiscontinued() {
        when(productRepository.findByQuantityLessThanEqualAndStatusNot(5, ProductStatus.DISCONTINUED))
                .thenReturn(Flux.just(laptop));

        StepVerifier.create(productService.getLowStockProducts(5))
                .expectNext(laptop)
                .verifyComplete();
    }

    // ---------- Stock methods ----------

    @Test
    void checkStock_enoughUnits_returnsTrue() {
        when(productRepository.findById("p1")).thenReturn(Mono.just(laptop));

        StepVerifier.create(productService.checkStock("p1", 5))
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void checkStock_tooFewUnits_returnsFalse() {
        when(productRepository.findById("p1")).thenReturn(Mono.just(laptop));

        StepVerifier.create(productService.checkStock("p1", 50))
                .expectNext(false)
                .verifyComplete();
    }

    @Test
    void decreaseStock_enoughUnits_reducesQuantity() {
        when(productRepository.findById("p1")).thenReturn(Mono.just(laptop));
        saveReturnsArgument();

        StepVerifier.create(productService.decreaseStock("p1", 3))
                .expectNextMatches(p -> p.getQuantity() == 7
                        && p.getStatus() == ProductStatus.AVAILABLE)
                .verifyComplete();
    }

    @Test
    void decreaseStock_toZero_setsOutOfStock() {
        when(productRepository.findById("p1")).thenReturn(Mono.just(laptop));
        saveReturnsArgument();

        StepVerifier.create(productService.decreaseStock("p1", 10))
                .expectNextMatches(p -> p.getQuantity() == 0
                        && p.getStatus() == ProductStatus.OUT_OF_STOCK)
                .verifyComplete();
    }

    @Test
    void decreaseStock_tooFewUnits_throwsAndDoesNotSave() {
        when(productRepository.findById("p1")).thenReturn(Mono.just(laptop));

        StepVerifier.create(productService.decreaseStock("p1", 11))
                .expectError(InsufficientStockException.class)
                .verify();
        verify(productRepository, never()).save(any());
    }

    @Test
    void decreaseStock_discontinued_throws() {
        laptop.setStatus(ProductStatus.DISCONTINUED);
        when(productRepository.findById("p1")).thenReturn(Mono.just(laptop));

        StepVerifier.create(productService.decreaseStock("p1", 1))
                .expectError(InsufficientStockException.class)
                .verify();
    }

    @Test
    void increaseStock_fromZero_setsAvailable() {
        laptop.setQuantity(0);
        laptop.setStatus(ProductStatus.OUT_OF_STOCK);
        when(productRepository.findById("p1")).thenReturn(Mono.just(laptop));
        saveReturnsArgument();

        StepVerifier.create(productService.increaseStock("p1", 2))
                .expectNextMatches(p -> p.getQuantity() == 2
                        && p.getStatus() == ProductStatus.AVAILABLE)
                .verifyComplete();
    }
}
