/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms2.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

// Stores API activity metadata in MongoDB.
@Document(collection = "api_request_logs")
public record ApiRequestLog(
        @Id String id,
        String method,
        String endpoint,
        int status,
        long responseTimeMs,
        Instant timestamp
) {
}