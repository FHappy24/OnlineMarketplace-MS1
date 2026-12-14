/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * Order.java
 * MongoDB document for a customer order.
 * The total, date, status and timeline are set by OrderService.
 * The client sends the customer, the shipping address and the lines
 * (product id + quantity). Quantity must be at least 1.
 */
package com.marketplace.ms1.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Document(collection = "orders")
public class Order {

    private static final DateTimeFormatter LABEL =
            DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.CANADA);

    @Id
    private String id;

    @NotBlank(message = "Customer ID is required")
    @Indexed
    private String customerId;

    @NotEmpty(message = "An order needs at least one product")
    private List<@Valid OrderItem> items = new ArrayList<>();

    private Double totalAmount;

    private LocalDateTime orderDate;

    private String shippingAddress;

    private OrderStatus status;

    // Innovation feature: every status this order has been in, with the time.
    private List<StatusChange> timeline = new ArrayList<>();

    public Order() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }

    public Double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(Double totalAmount) { this.totalAmount = totalAmount; }

    public LocalDateTime getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }

    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }

    public List<StatusChange> getTimeline() { return timeline; }
    public void setTimeline(List<StatusChange> timeline) { this.timeline = timeline; }

    /** Formatted order date for the Thymeleaf pages. */
    @JsonIgnore
    public String getOrderDateLabel() {
        return orderDate == null ? "" : orderDate.format(LABEL);
    }
}
