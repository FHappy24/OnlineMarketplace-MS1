
package com.marketplace.ms1.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.marketplace.ms1.model.UserAccount;

import reactor.core.publisher.Mono;

public interface UserAccountRepository
        extends ReactiveMongoRepository<UserAccount, String> {

    // Find a user account by email
    Mono<UserAccount> findByEmail(String email);

    // Find a seller login account by seller ID
    Mono<UserAccount> findBySellerId(String sellerId);
}
