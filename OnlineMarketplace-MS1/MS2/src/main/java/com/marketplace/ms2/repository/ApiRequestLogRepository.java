/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms2.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.marketplace.ms2.model.ApiRequestLog;

import reactor.core.publisher.Flux;

public interface ApiRequestLogRepository
        extends ReactiveMongoRepository<ApiRequestLog, String> {

    // Retrieves the 100 most recent API requests.
    Flux<ApiRequestLog> findTop100ByOrderByTimestampDesc();
}