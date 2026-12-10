/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * Shared helpers for the product pages. All calls go through MS2.
 */

import axiosClient from "./axiosClient";

export const CATEGORIES = [
  "ELECTRONICS", "CLOTHING", "BOOKS", "HOME",
  "SPORTS", "TOYS", "BEAUTY", "OTHER",
];

// Same threshold MS1 uses for the low-stock alert.
export const LOW_STOCK_THRESHOLD = 5;

// "OUT_OF_STOCK" -> "Out of stock"
export function label(value) {
  if (!value) return "";
  const text = value.replaceAll("_", " ").toLowerCase();
  return text.charAt(0).toUpperCase() + text.slice(1);
}

export function money(value) {
  return Number(value ?? 0).toLocaleString("en-CA", {
    style: "currency",
    currency: "CAD",
  });
}

export function isLowStock(product) {
  return (
    product.status !== "DISCONTINUED" &&
    product.quantity != null &&
    product.quantity <= LOW_STOCK_THRESHOLD
  );
}

// Seller names for display. The seller list comes from the sellers module;
// if it isn't reachable (or the user isn't an admin) we fall back to IDs.
export async function loadSellers() {
  try {
    const response = await axiosClient.get("/sellers");
    return Array.isArray(response.data) ? response.data : [];
  } catch {
    return [];
  }
}

export function sellerName(sellers, sellerId) {
  const seller = sellers.find((s) => s.id === sellerId);
  return seller ? seller.businessName || seller.name : sellerId;
}
