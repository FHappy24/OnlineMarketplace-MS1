/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * StatusChange.java
 * One step on an order's status timeline (innovation feature).
 * Each time the status changes we keep the new status and the time,
 * so the order page can show Placed -> Processing -> Shipped -> Delivered.
 */
package com.marketplace.ms1.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class StatusChange {

    private static final DateTimeFormatter LABEL =
            DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.CANADA);

    private OrderStatus status;
    private LocalDateTime changedAt;

    public StatusChange() {
    }

    public StatusChange(OrderStatus status, LocalDateTime changedAt) {
        this.status = status;
        this.changedAt = changedAt;
    }

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }

    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }

    /** Formatted time for the Thymeleaf timeline. Not sent as its own JSON field. */
    @JsonIgnore
    public String getChangedAtLabel() {
        return changedAt == null ? "" : changedAt.format(LABEL);
    }
}
