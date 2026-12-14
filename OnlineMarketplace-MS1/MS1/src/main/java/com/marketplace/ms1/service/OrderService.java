/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderService.java
 * Business rules for orders. Every method returns a Mono or a Flux.
 *
 * When a customer places an order this service:
 *   - checks the customer exists
 *   - takes stock with ProductService.decreaseStock() (Role 2)
 *   - rejects the order with 409 if there is not enough stock
 *   - puts stock back if a later line fails, so a rejected order
 *     does not keep the units from the lines that succeeded
 *   - calculates the total from the product price times the quantity
 *
 * Status can only move Placed -> Processing -> Shipped -> Delivered.
 * Cancel is allowed until the order is delivered, and it puts the
 * stock back with increaseStock(). Cancelling also adds a step to
 * the status timeline.
 */
package com.marketplace.ms1.service;

import com.marketplace.ms1.exception.OrderNotFoundException;
import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderItem;
import com.marketplace.ms1.model.OrderStatus;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.model.StatusChange;
import com.marketplace.ms1.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerService customerService;
    private final ProductService productService;

    public OrderService(OrderRepository orderRepository,
                        CustomerService customerService,
                        ProductService productService) {
        this.orderRepository = orderRepository;
        this.customerService = customerService;
        this.productService = productService;
    }

    // ---------- Read ----------

    /** Returns every order, newest first. */
    public Flux<Order> getAllOrders() {
        return orderRepository.findAll().sort(newestFirst());
    }

    /** Returns one order, or OrderNotFoundException (404) if the ID does not exist. */
    public Mono<Order> getOrderById(String id) {
        return orderRepository.findById(id)
                .switchIfEmpty(Mono.error(new OrderNotFoundException(id)));
    }

    /** Returns one customer's orders, newest first. This is the order history. */
    public Flux<Order> getOrdersByCustomer(String customerId) {
        if (!StringUtils.hasText(customerId)) {
            return Flux.error(badRequest("Customer ID is required"));
        }
        return orderRepository.findByCustomerId(customerId).sort(newestFirst());
    }

    // ---------- Place / update / status / cancel ----------

    /**
     * Places an order. The total is calculated here, not taken from the client.
     * Stock is reduced only if every line can be filled.
     */
    public Mono<Order> placeOrder(Order request) {
        String itemError = validateItems(request.getItems());
        if (itemError != null) {
            return Mono.error(badRequest(itemError));
        }
        if (!StringUtils.hasText(request.getCustomerId())) {
            return Mono.error(badRequest("Customer ID is required"));
        }

        return customerService.getCustomerById(request.getCustomerId().trim())
                .flatMap(customer -> {
                    String address = shippingAddress(request.getShippingAddress(), customer);
                    if (!StringUtils.hasText(address)) {
                        return Mono.error(badRequest("Shipping address is required"));
                    }
                    return reserveStock(request.getItems())
                            .flatMap(lines -> {
                                Order order = new Order();
                                order.setCustomerId(customer.getId());
                                order.setItems(lines);
                                order.setTotalAmount(totalOf(lines));
                                order.setOrderDate(LocalDateTime.now());
                                order.setShippingAddress(address);
                                order.setStatus(OrderStatus.PLACED);
                                order.setTimeline(new ArrayList<>());
                                recordStatus(order, OrderStatus.PLACED, order.getOrderDate());
                                return orderRepository.save(order);
                            });
                });
    }

    /**
     * Updates the shipping address. Line items can also be replaced, but
     * only while the order is still Placed: the old stock is put back and
     * the new lines are reserved. Delivered and cancelled orders are locked.
     */
    public Mono<Order> updateOrder(String id, Order updated) {
        return getOrderById(id).flatMap(existing -> {
            if (existing.getStatus() == OrderStatus.DELIVERED
                    || existing.getStatus() == OrderStatus.CANCELLED) {
                return Mono.error(badRequest(
                        "Delivered and cancelled orders can't be changed"));
            }

            boolean hasItems = updated.getItems() != null && !updated.getItems().isEmpty();
            if (hasItems) {
                String itemError = validateItems(updated.getItems());
                if (itemError != null) {
                    return Mono.error(badRequest(itemError));
                }
                if (existing.getStatus() != OrderStatus.PLACED) {
                    return Mono.error(badRequest(
                            "Products can only be changed while the order is still Placed"));
                }
            }

            if (StringUtils.hasText(updated.getShippingAddress())) {
                existing.setShippingAddress(updated.getShippingAddress().trim());
            }

            if (!hasItems) {
                return orderRepository.save(existing);
            }

            List<OrderItem> previous = new ArrayList<>(existing.getItems());
            return restoreStock(previous)
                    .then(Mono.defer(() -> reserveStock(updated.getItems())
                            .flatMap(lines -> {
                                existing.setItems(lines);
                                existing.setTotalAmount(totalOf(lines));
                                return orderRepository.save(existing);
                            })
                            // The old units were already returned. If the new
                            // lines cannot be reserved, take the old lines again
                            // so the stock matches the order that is still saved.
                            .onErrorResume(error -> reserveStock(previous)
                                    .onErrorResume(rollbackError -> Mono.empty())
                                    .then(Mono.error(error)))));
        });
    }

    /**
     * Moves the order to a new status when the change is allowed.
     * Cancel puts the stock back. Any other jump (for example Placed
     * straight to Shipped) is rejected with 400.
     */
    public Mono<Order> updateStatus(String id, OrderStatus next) {
        if (next == null) {
            return Mono.error(badRequest("Status is required"));
        }
        return getOrderById(id).flatMap(order -> {
            if (order.getStatus() == null || !order.getStatus().canMoveTo(next)) {
                return Mono.error(badRequest(invalidStatusMessage(order.getStatus(), next)));
            }
            Mono<Void> stock = next == OrderStatus.CANCELLED
                    ? restoreStock(order.getItems())
                    : Mono.empty();
            return stock.then(Mono.defer(() -> {
                order.setStatus(next);
                recordStatus(order, next, LocalDateTime.now());
                return orderRepository.save(order);
            }));
        });
    }

    /** Cancels an order. Same rules as updateStatus(CANCELLED), including stock. */
    public Mono<Order> cancelOrder(String id) {
        return updateStatus(id, OrderStatus.CANCELLED);
    }

    // ---------- Stock and totals ----------

    /**
     * Takes stock for every line, one after another.
     * Two lines for the same product are combined first.
     * If a line fails, the lines that already succeeded are put back.
     */
    private Mono<List<OrderItem>> reserveStock(List<OrderItem> requested) {
        List<OrderItem> reserved = new ArrayList<>();
        return Flux.fromIterable(mergeQuantities(requested))
                .concatMap(item -> productService.decreaseStock(item.getProductId(), item.getQuantity())
                        .map(product -> {
                            OrderItem line = lineFromProduct(product, item.getQuantity());
                            reserved.add(line);
                            return line;
                        }))
                .collectList()
                .onErrorResume(error -> restoreStock(reserved)
                        .onErrorResume(rollbackError -> Mono.empty())
                        .then(Mono.error(error)));
    }

    /** Puts every line's quantity back into stock. Used on cancel and on rollback. */
    private Mono<Void> restoreStock(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return Mono.empty();
        }
        return Flux.fromIterable(items)
                .concatMap(item -> productService.increaseStock(item.getProductId(), item.getQuantity()))
                .then();
    }

    /** Builds a saved line from the product ProductService just updated. */
    private OrderItem lineFromProduct(Product product, int quantity) {
        OrderItem line = new OrderItem();
        line.setProductId(product.getId());
        line.setProductName(product.getName());
        line.setQuantity(quantity);
        double price = product.getPrice() == null ? 0.0 : product.getPrice();
        line.setUnitPrice(money(price));
        line.setLineTotal(money(price * quantity));
        return line;
    }

    /** Adds quantities when the same product appears more than once. */
    private List<OrderItem> mergeQuantities(List<OrderItem> items) {
        Map<String, OrderItem> merged = new LinkedHashMap<>();
        for (OrderItem item : items) {
            OrderItem existing = merged.get(item.getProductId());
            if (existing == null) {
                merged.put(item.getProductId(), new OrderItem(item.getProductId(), item.getQuantity()));
            } else {
                existing.setQuantity(existing.getQuantity() + item.getQuantity());
            }
        }
        return new ArrayList<>(merged.values());
    }

    /** Price times quantity, added up and rounded to cents. */
    private double totalOf(List<OrderItem> lines) {
        double total = 0.0;
        for (OrderItem line : lines) {
            total += line.getLineTotal() == null ? 0.0 : line.getLineTotal();
        }
        return money(total);
    }

    /** Rounds to two decimal places so money does not pick up binary noise. */
    private double money(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }

    /**
     * Uses the address on the request, or the customer's address when
     * the request left it blank.
     */
    private String shippingAddress(String requested, Customer customer) {
        if (StringUtils.hasText(requested)) {
            return requested.trim();
        }
        String address = customer.getShippingAddress() == null ? "" : customer.getShippingAddress().trim();
        if (StringUtils.hasText(customer.getCity())) {
            address = address.isEmpty()
                    ? customer.getCity().trim()
                    : address + ", " + customer.getCity().trim();
        }
        return address;
    }

    /**
     * Checks that there is at least one line, each with a product id
     * and a quantity greater than 0. Returns an error message, or null.
     */
    private String validateItems(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return "An order needs at least one product";
        }
        for (OrderItem item : items) {
            if (item == null || !StringUtils.hasText(item.getProductId())) {
                return "Each line needs a product";
            }
            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                return "Quantity must be greater than 0";
            }
        }
        return null;
    }

    /** Adds one step to the timeline. Creates the list if an older order has none. */
    private void recordStatus(Order order, OrderStatus status, LocalDateTime when) {
        if (order.getTimeline() == null) {
            order.setTimeline(new ArrayList<>());
        }
        order.getTimeline().add(new StatusChange(status, when));
    }

    /** Explains which status change was rejected. */
    private String invalidStatusMessage(OrderStatus current, OrderStatus next) {
        String from = current == null ? "an unknown status" : current.label();
        String to = next == null ? "an unknown status" : next.label();
        return "Can't change an order from " + from + " to " + to
                + ". Allowed path is Placed → Processing → Shipped → Delivered,"
                + " or Cancel before it is delivered.";
    }

    /** Newest order date first. Orders with no date go last. */
    private Comparator<Order> newestFirst() {
        return Comparator.comparing(Order::getOrderDate, Comparator.nullsFirst(Comparator.naturalOrder()))
                .reversed();
    }

    /** Builds a 400 Bad Request error with a message. */
    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
