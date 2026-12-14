/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderPageController.java
 * Thymeleaf pages for orders in Microservice 1:
 *
 *   GET  /orders                     order history, optional ?customerId=
 *   GET  /orders/new                 form to place an order
 *   GET  /orders/{id}                order details, status and timeline
 *   POST /orders/save                place the order from the form
 *   POST /orders/{id}/status         move the status one allowed step
 *   POST /orders/{id}/shipping       change the shipping address
 *   POST /orders/{id}/cancel         cancel and return the stock
 */
package com.marketplace.ms1.controller;

import com.marketplace.ms1.model.Customer;
import com.marketplace.ms1.model.Order;
import com.marketplace.ms1.model.OrderItem;
import com.marketplace.ms1.model.OrderStatus;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.model.ProductStatus;
import com.marketplace.ms1.service.CustomerService;
import com.marketplace.ms1.service.OrderService;
import com.marketplace.ms1.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/orders")
public class OrderPageController {

    private final OrderService orderService;
    private final CustomerService customerService;
    private final ProductService productService;

    public OrderPageController(OrderService orderService,
                               CustomerService customerService,
                               ProductService productService) {
        this.orderService = orderService;
        this.customerService = customerService;
        this.productService = productService;
    }

    /** Lists orders. With customerId, shows that customer's history only. */
    @GetMapping
    public Mono<String> showOrders(@RequestParam(required = false) String customerId, Model model) {
        Flux<Order> orders = StringUtils.hasText(customerId)
                ? orderService.getOrdersByCustomer(customerId)
                : orderService.getAllOrders();

        model.addAttribute("selectedCustomerId", customerId);
        model.addAttribute("activeNav", "orders");

        return Mono.zip(orders.collectList(), customerService.getAllCustomers().collectList())
                .map(result -> {
                    model.addAttribute("orders", result.getT1());
                    model.addAttribute("customers", result.getT2());
                    model.addAttribute("customerNames", customerNameMap(result.getT2()));
                    return "orders";
                });
    }

    /** Shows the form used to pick a customer, products and quantities. */
    @GetMapping("/new")
    public Mono<String> showPlaceOrderForm(Model model) {
        return showPlaceForm(model, null);
    }

    /** Shows one order: lines, total, the next statuses, and the timeline. */
    @GetMapping("/{id}")
    public Mono<String> showOrderDetails(@PathVariable String id, Model model) {
        return loadDetails(id, model);
    }

    /**
     * Places an order from the form.
     * Quantity inputs are named qty_{productId}. In WebFlux, form fields
     * are read from the request body, the same way the product pages do.
     */
    @PostMapping("/save")
    public Mono<String> placeOrder(ServerWebExchange exchange, Model model) {
        return exchange.getFormData().flatMap(form -> {
            Order order = new Order();
            order.setCustomerId(form.getFirst("customerId"));
            order.setShippingAddress(form.getFirst("shippingAddress"));

            List<OrderItem> items = new ArrayList<>();
            for (String key : form.keySet()) {
                if (!key.startsWith("qty_")) {
                    continue;
                }
                String raw = form.getFirst(key);
                if (!StringUtils.hasText(raw)) {
                    continue;
                }
                int quantity;
                try {
                    quantity = Integer.parseInt(raw.trim());
                } catch (NumberFormatException ex) {
                    return showPlaceForm(model, "Enter a whole number for each quantity");
                }
                if (quantity < 0) {
                    return showPlaceForm(model, "Quantity cannot be negative");
                }
                if (quantity == 0) {
                    continue;
                }
                items.add(new OrderItem(key.substring(4), quantity));
            }
            order.setItems(items);

            return orderService.placeOrder(order)
                    .map(saved -> "redirect:/orders/" + saved.getId())
                    .onErrorResume(ResponseStatusException.class,
                            error -> showPlaceForm(model, error.getReason()));
        });
    }

    /** Updates the shipping address from the details page. */
    @PostMapping("/{id}/shipping")
    public Mono<String> updateShipping(@PathVariable String id,
                                       ServerWebExchange exchange,
                                       Model model) {
        return exchange.getFormData().flatMap(form -> {
            Order update = new Order();
            update.setShippingAddress(form.getFirst("shippingAddress"));
            return orderService.updateOrder(id, update)
                    .thenReturn("redirect:/orders/" + id)
                    .onErrorResume(ResponseStatusException.class,
                            error -> showDetailsWithError(id, error.getReason(), model));
        });
    }

    /** Moves the status one allowed step from the details page. */
    @PostMapping("/{id}/status")
    public Mono<String> updateStatus(@PathVariable String id,
                                     ServerWebExchange exchange,
                                     Model model) {
        return exchange.getFormData().flatMap(form -> {
            OrderStatus status;
            try {
                status = OrderStatus.valueOf(form.getFirst("status"));
            } catch (IllegalArgumentException | NullPointerException ex) {
                return showDetailsWithError(id, "Please choose a valid status", model);
            }
            return orderService.updateStatus(id, status)
                    .thenReturn("redirect:/orders/" + id)
                    .onErrorResume(ResponseStatusException.class,
                            error -> showDetailsWithError(id, error.getReason(), model));
        });
    }

    /** Cancels the order and sends the user back to the details page. */
    @PostMapping("/{id}/cancel")
    public Mono<String> cancelOrder(@PathVariable String id, Model model) {
        return orderService.cancelOrder(id)
                .thenReturn("redirect:/orders/" + id)
                .onErrorResume(ResponseStatusException.class,
                        error -> showDetailsWithError(id, error.getReason(), model));
    }

    // ---------- Helpers ----------

    /** Loads customers and products that can still be ordered, for the place-order form. */
    private Mono<String> showPlaceForm(Model model, String errorMessage) {
        model.addAttribute("errorMessage", errorMessage);
        model.addAttribute("activeNav", "place-order");
        return Mono.zip(
                        customerService.getAllCustomers().collectList(),
                        productService.getAllProducts()
                                .filter(this::canOrder)
                                .collectList())
                .map(result -> {
                    model.addAttribute("customers", result.getT1());
                    model.addAttribute("products", result.getT2());
                    return "order-form";
                });
    }

    /** True when the product is still for sale and has at least one unit. */
    private boolean canOrder(Product product) {
        return product.getStatus() == ProductStatus.AVAILABLE
                && product.getQuantity() != null
                && product.getQuantity() > 0;
    }

    /** Loads one order plus the customer name and the statuses it can move to. */
    private Mono<String> loadDetails(String id, Model model) {
        model.addAttribute("activeNav", "orders");
        return orderService.getOrderById(id)
                .flatMap(order -> customerService.getCustomerById(order.getCustomerId())
                        .map(this::customerLabel)
                        .onErrorReturn("Unknown customer")
                        .map(customerName -> {
                            model.addAttribute("order", order);
                            model.addAttribute("customerName", customerName);
                            model.addAttribute("nextStatuses",
                                    order.getStatus() == null
                                            ? List.of()
                                            : order.getStatus().allowedTransitions());
                            return "order-details";
                        }));
    }

    /** Reloads the details page and shows a message from a failed action. */
    private Mono<String> showDetailsWithError(String id, String message, Model model) {
        model.addAttribute("errorMessage", message);
        return loadDetails(id, model);
    }

    /** "Alex Morgan" for the history table. */
    private String customerLabel(Customer customer) {
        return customer.getFirstName() + " " + customer.getLastName();
    }

    /** Map of customer id -> name, so the history table does not look up each row. */
    private Map<String, String> customerNameMap(List<Customer> customers) {
        Map<String, String> names = new HashMap<>();
        for (Customer customer : customers) {
            names.put(customer.getId(), customerLabel(customer));
        }
        return names;
    }
}
