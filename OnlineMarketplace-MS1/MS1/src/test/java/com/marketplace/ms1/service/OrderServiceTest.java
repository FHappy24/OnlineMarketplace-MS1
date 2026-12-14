/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderServiceTest.java
 * Unit tests for OrderService. The repository, CustomerService and
 * ProductService are mocked, so no database is needed. StepVerifier
 * checks what each Mono or Flux emits, including low stock and a
 * status change that skips a step.
 */
package com.marketplace.ms1.service;

import com.marketplace.ms1.exception.InsufficientStockException;
import com.marketplace.ms1.exception.OrderNotFoundException;
import com.marketplace.ms1.model.Category;
import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderItem;
import com.marketplace.ms1.model.OrderStatus;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CustomerService customerService;

    @Mock
    private ProductService productService;

    @InjectMocks
    private OrderService orderService;

    private Customer alex;
    private Product headphones;
    private Product mug;

    /** Sample customer and two products used by the place-order tests. */
    @BeforeEach
    void setUp() {
        alex = new Customer("Alex", "Morgan", "alex.morgan@email.com",
                "4165550199", "88 King Street", "Toronto", "Canada");
        alex.setId("c1");

        headphones = product("p1", "Wireless Headphones", 129.99);
        mug = product("p2", "Ceramic Mug Set", 24.99);
    }

    /** Makes repository.save() return the order it was given. */
    private void saveReturnsArgument() {
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
    }

    private Product product(String id, String name, double price) {
        Product product = new Product(name, "Sample", Category.ELECTRONICS, price, 10, null, "seller1");
        product.setId(id);
        return product;
    }

    private Order request(OrderItem... items) {
        Order order = new Order();
        order.setCustomerId("c1");
        order.setShippingAddress("88 King Street");
        order.setItems(List.of(items));
        return order;
    }

    @Test
    void placeOrder_calculatesTotalAndSetsPlaced() {
        when(customerService.getCustomerById("c1")).thenReturn(Mono.just(alex));
        when(productService.decreaseStock("p1", 2)).thenReturn(Mono.just(headphones));
        when(productService.decreaseStock("p2", 1)).thenReturn(Mono.just(mug));
        saveReturnsArgument();

        StepVerifier.create(orderService.placeOrder(request(
                        new OrderItem("p1", 2),
                        new OrderItem("p2", 1))))
                .assertNext(order -> {
                    assertEquals(OrderStatus.PLACED, order.getStatus());
                    assertEquals(284.97, order.getTotalAmount());
                    assertEquals(2, order.getItems().size());
                    assertEquals(259.98, order.getItems().get(0).getLineTotal());
                    assertEquals("Wireless Headphones", order.getItems().get(0).getProductName());
                    assertEquals(1, order.getTimeline().size());
                    assertEquals(OrderStatus.PLACED, order.getTimeline().get(0).getStatus());
                })
                .verifyComplete();
    }

    @Test
    void placeOrder_usesProductPriceNotThePriceSentByTheClient() {
        when(customerService.getCustomerById("c1")).thenReturn(Mono.just(alex));
        when(productService.decreaseStock("p1", 2)).thenReturn(Mono.just(headphones));
        saveReturnsArgument();

        OrderItem tampered = new OrderItem("p1", 2);
        tampered.setUnitPrice(1.0);
        tampered.setLineTotal(2.0);

        StepVerifier.create(orderService.placeOrder(request(tampered)))
                .assertNext(order -> assertEquals(259.98, order.getTotalAmount()))
                .verifyComplete();
    }

    @Test
    void placeOrder_mergesTwoLinesForTheSameProduct() {
        when(customerService.getCustomerById("c1")).thenReturn(Mono.just(alex));
        when(productService.decreaseStock("p1", 3)).thenReturn(Mono.just(headphones));
        saveReturnsArgument();

        StepVerifier.create(orderService.placeOrder(request(
                        new OrderItem("p1", 1),
                        new OrderItem("p1", 2))))
                .assertNext(order -> {
                    assertEquals(1, order.getItems().size());
                    assertEquals(3, order.getItems().get(0).getQuantity());
                })
                .verifyComplete();

        verify(productService).decreaseStock("p1", 3);
    }

    @Test
    void placeOrder_notEnoughStock_rejectsAndPutsEarlierLinesBack() {
        when(customerService.getCustomerById("c1")).thenReturn(Mono.just(alex));
        when(productService.decreaseStock("p1", 2)).thenReturn(Mono.just(headphones));
        when(productService.decreaseStock("p2", 5))
                .thenReturn(Mono.error(new InsufficientStockException("Ceramic Mug Set", 5, 2)));
        when(productService.increaseStock("p1", 2)).thenReturn(Mono.just(headphones));

        StepVerifier.create(orderService.placeOrder(request(
                        new OrderItem("p1", 2),
                        new OrderItem("p2", 5))))
                .expectError(InsufficientStockException.class)
                .verify();

        verify(productService).increaseStock("p1", 2);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void placeOrder_noItems_returns400() {
        StepVerifier.create(orderService.placeOrder(request()))
                .expectErrorMatches(error -> error instanceof ResponseStatusException
                        && ((ResponseStatusException) error).getStatusCode().value() == 400)
                .verify();

        verify(productService, never()).decreaseStock(any(), anyInt());
    }

    @Test
    void placeOrder_blankAddress_usesTheCustomerAddress() {
        when(customerService.getCustomerById("c1")).thenReturn(Mono.just(alex));
        when(productService.decreaseStock("p1", 1)).thenReturn(Mono.just(headphones));
        saveReturnsArgument();

        Order order = request(new OrderItem("p1", 1));
        order.setShippingAddress("  ");

        StepVerifier.create(orderService.placeOrder(order))
                .assertNext(saved -> assertEquals("88 King Street, Toronto", saved.getShippingAddress()))
                .verifyComplete();
    }

    @Test
    void getOrderById_missing_throwsNotFound() {
        when(orderRepository.findById("nope")).thenReturn(Mono.empty());

        StepVerifier.create(orderService.getOrderById("nope"))
                .expectError(OrderNotFoundException.class)
                .verify();
    }

    @Test
    void getAllOrders_returnsNewestFirst() {
        Order older = new Order();
        older.setOrderDate(LocalDateTime.of(2026, 12, 1, 9, 0));
        Order newer = new Order();
        newer.setOrderDate(LocalDateTime.of(2026, 12, 10, 9, 0));
        when(orderRepository.findAll()).thenReturn(Flux.just(older, newer));

        StepVerifier.create(orderService.getAllOrders())
                .expectNext(newer)
                .expectNext(older)
                .verifyComplete();
    }

    @Test
    void updateStatus_placedToProcessing_isAllowed() {
        Order order = placedOrder();
        when(orderRepository.findById("o1")).thenReturn(Mono.just(order));
        saveReturnsArgument();

        StepVerifier.create(orderService.updateStatus("o1", OrderStatus.PROCESSING))
                .assertNext(saved -> {
                    assertEquals(OrderStatus.PROCESSING, saved.getStatus());
                    assertEquals(2, saved.getTimeline().size());
                })
                .verifyComplete();

        verify(productService, never()).increaseStock(any(), anyInt());
    }

    @Test
    void updateStatus_placedToShipped_isRejected() {
        when(orderRepository.findById("o1")).thenReturn(Mono.just(placedOrder()));

        StepVerifier.create(orderService.updateStatus("o1", OrderStatus.SHIPPED))
                .expectErrorMatches(error -> error instanceof ResponseStatusException
                        && ((ResponseStatusException) error).getReason().contains("Can't change"))
                .verify();

        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancelOrder_fromPlaced_restoresStock() {
        Order order = placedOrder();
        when(orderRepository.findById("o1")).thenReturn(Mono.just(order));
        when(productService.increaseStock("p1", 2)).thenReturn(Mono.just(headphones));
        saveReturnsArgument();

        StepVerifier.create(orderService.cancelOrder("o1"))
                .assertNext(saved -> {
                    assertEquals(OrderStatus.CANCELLED, saved.getStatus());
                    assertEquals(OrderStatus.CANCELLED, saved.getTimeline().get(1).getStatus());
                })
                .verifyComplete();

        verify(productService).increaseStock("p1", 2);
    }

    @Test
    void cancelOrder_afterDelivered_isRejected() {
        Order order = placedOrder();
        order.setStatus(OrderStatus.DELIVERED);
        when(orderRepository.findById("o1")).thenReturn(Mono.just(order));

        StepVerifier.create(orderService.cancelOrder("o1"))
                .expectError(ResponseStatusException.class)
                .verify();

        verify(productService, never()).increaseStock(eq("p1"), anyInt());
    }

    /** An order that has already been placed, with one line and a timeline step. */
    private Order placedOrder() {
        Order order = new Order();
        order.setId("o1");
        order.setCustomerId("c1");
        order.setStatus(OrderStatus.PLACED);
        order.setItems(List.of(line("p1", "Wireless Headphones", 2, 129.99)));
        order.getTimeline().add(new com.marketplace.ms1.model.StatusChange(
                OrderStatus.PLACED, LocalDateTime.of(2026, 12, 14, 10, 0)));
        return order;
    }

    private OrderItem line(String productId, String name, int quantity, double price) {
        OrderItem item = new OrderItem(productId, quantity);
        item.setProductName(name);
        item.setUnitPrice(price);
        item.setLineTotal(price * quantity);
        return item;
    }
}
