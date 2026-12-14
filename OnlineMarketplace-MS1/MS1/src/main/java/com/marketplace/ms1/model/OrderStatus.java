/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * OrderStatus.java
 * Where an order is in its life.
 * The only forward path is Placed -> Processing -> Shipped -> Delivered.
 * Cancel is allowed until the order has been delivered.
 */
package com.marketplace.ms1.model;

import java.util.ArrayList;
import java.util.List;

public enum OrderStatus {
    PLACED,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    /** True when this status is allowed to change into next. */
    public boolean canMoveTo(OrderStatus next) {
        if (next == null || next == this) {
            return false;
        }
        return switch (this) {
            case PLACED -> next == PROCESSING || next == CANCELLED;
            case PROCESSING -> next == SHIPPED || next == CANCELLED;
            case SHIPPED -> next == DELIVERED || next == CANCELLED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    /** Statuses this order is allowed to move to, in display order. */
    public List<OrderStatus> allowedTransitions() {
        List<OrderStatus> next = new ArrayList<>();
        for (OrderStatus status : values()) {
            if (canMoveTo(status)) {
                next.add(status);
            }
        }
        return next;
    }

    /** "PROCESSING" -> "Processing", for the pages. */
    public String label() {
        String lower = name().toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
