
package com.marketplace.ms1.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import com.marketplace.ms1.model.Seller;
import reactor.core.publisher.Mono;

public interface SellerRepository extends ReactiveMongoRepository<Seller, String> {

    Mono<Seller> findByEmail(String email);

}
