/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * ProductStatus.java
 * Availability status of a product.
 * AVAILABLE and OUT_OF_STOCK are set automatically from the quantity.
 * DISCONTINUED is only set by a user and stays until a user changes it.
 */
package com.marketplace.ms1.model;

public enum ProductStatus {
    AVAILABLE,
    OUT_OF_STOCK,
    DISCONTINUED
}
