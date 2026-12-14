/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderDataInitializer.java
 * Places one sample order on startup when the orders collection is empty,
 * a customer exists (or can be created), and a product is in stock.
 * It goes through OrderService, so the sample order reduces stock the
 * same way a real order does. It does nothing if an order already exists.
 */
package com.marketplace.ms1.config;

import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderItem;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.model.ProductStatus;
import com.marketplace.ms1.repository.CustomerRepository;
import com.marketplace.ms1.repository.OrderRepository;
import com.marketplace.ms1.repository.ProductRepository;
import com.marketplace.ms1.service.OrderService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

import java.util.List;

@Configuration
public class OrderDataInitializer {

    @Bean
    public CommandLineRunner initializeSampleOrders(OrderRepository orderRepository,
                                                    CustomerRepository customerRepository,
                                                    ProductRepository productRepository,
                                                    OrderService orderService) {
        return args -> orderRepository.count()
                .filter(count -> count == 0)
                .flatMap(empty -> productRepository.findAll()
                        .filter(product -> product.getStatus() == ProductStatus.AVAILABLE
                                && product.getQuantity() != null
                                && product.getQuantity() > 0)
                        .next())
                .flatMap(product -> firstCustomer(customerRepository)
                        .flatMap(customer -> orderService.placeOrder(sampleOrder(customer, product))))
                .then()
                .onErrorResume(error -> {
                    System.err.println("Sample order was not added: " + error.getMessage());
                    return Mono.empty();
                })
                .block();
    }

    /** Uses the first customer, or registers one demo customer when the collection is empty. */
    private Mono<Customer> firstCustomer(CustomerRepository customerRepository) {
        return customerRepository.findAll()
                .next()
                .switchIfEmpty(Mono.defer(() -> customerRepository.save(new Customer(
                        "Alex",
                        "Morgan",
                        "alex.morgan@email.com",
                        "4165550199",
                        "88 King Street",
                        "Toronto",
                        "Canada"))));
    }

    /** One unit of the first product that is still for sale. */
    private Order sampleOrder(Customer customer, Product product) {
        Order order = new Order();
        order.setCustomerId(customer.getId());
        order.setShippingAddress(customer.getShippingAddress());
        order.setItems(List.of(new OrderItem(product.getId(), 1)));
        return order;
    }
}
