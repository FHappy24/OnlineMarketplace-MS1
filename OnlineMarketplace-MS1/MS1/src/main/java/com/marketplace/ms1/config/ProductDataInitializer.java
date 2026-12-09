/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * ProductDataInitializer.java
 * Adds sample products on startup so there is data to demo.
 * It only runs when the products collection is empty AND at least one
 * seller exists. Products are shared out between the existing sellers.
 */
package com.marketplace.ms1.config;

import com.marketplace.ms1.model.Category;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.model.ProductStatus;
import com.marketplace.ms1.model.Seller;
import com.marketplace.ms1.repository.ProductRepository;
import com.marketplace.ms1.repository.SellerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class ProductDataInitializer {

    @Bean
    public CommandLineRunner initializeProducts(ProductRepository productRepository,
                                                SellerRepository sellerRepository) {
        return args -> productRepository.count()
                .filter(count -> count == 0)
                .flatMap(empty -> sellerRepository.findAll().collectList())
                .filter(sellers -> !sellers.isEmpty())
                .flatMapMany(sellers -> productRepository.saveAll(buildSampleProducts(sellers)))
                .then()
                .onErrorResume(error -> {
                    System.err.println("Sample products were not added: " + error.getMessage());
                    return Mono.empty();
                })
                .block();
    }

    /** Builds eight sample products, assigning them to the sellers in turn. */
    private Flux<Product> buildSampleProducts(List<Seller> sellers) {
        List<Product> products = new ArrayList<>();

        products.add(sample("Wireless Headphones", "Bluetooth over-ear headphones with noise cancelling",
                Category.ELECTRONICS, 129.99, 25));
        products.add(sample("USB-C Charger", "65W fast charger for laptops and phones",
                Category.ELECTRONICS, 39.99, 3));        // low stock, shows in the alert
        products.add(sample("Denim Jacket", "Classic blue denim jacket, unisex",
                Category.CLOTHING, 74.50, 12));
        products.add(sample("Running Shoes", "Lightweight running shoes",
                Category.SPORTS, 89.00, 0));             // out of stock
        products.add(sample("Java Programming Book", "Beginner to advanced Java guide",
                Category.BOOKS, 45.00, 8));
        products.add(sample("Ceramic Mug Set", "Set of four 350 ml mugs",
                Category.HOME, 24.99, 2));               // low stock
        products.add(sample("Board Game", "Family strategy board game for 2-6 players",
                Category.TOYS, 34.99, 15));
        Product oldModel = sample("Old Tablet Model", "Previous-generation 10-inch tablet",
                Category.ELECTRONICS, 199.99, 4);
        oldModel.setStatus(ProductStatus.DISCONTINUED);  // discontinued example
        products.add(oldModel);

        for (int i = 0; i < products.size(); i++) {
            products.get(i).setSellerId(sellers.get(i % sellers.size()).getId());
        }
        return Flux.fromIterable(products);
    }

    /** Creates one product with its status set from the quantity. */
    private Product sample(String name, String description, Category category,
                           double price, int quantity) {
        Product product = new Product(name, description, category, price, quantity, null, null);
        product.setStatus(quantity == 0 ? ProductStatus.OUT_OF_STOCK : ProductStatus.AVAILABLE);
        return product;
    }
}
