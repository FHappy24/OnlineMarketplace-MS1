
package com.marketplace.ms1.service;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.marketplace.ms1.model.Seller;
import com.marketplace.ms1.repository.SellerRepository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class SellerService {

    private final SellerRepository sellerRepository;

    public SellerService(SellerRepository sellerRepository) {
        this.sellerRepository = sellerRepository;
    }

    // Get all sellers
    public Flux<Seller> getAllSellers() {
        return sellerRepository.findAll();
    }

    // Get seller by ID
    public Mono<Seller> getSellerById(String id) {
        return sellerRepository.findById(id)
                .switchIfEmpty(Mono.error(
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Seller not found"
                    )
                ));
    }

    // Get seller by email
    public Mono<Seller> getSellerByEmail(String email) {
        return sellerRepository.findByEmail(email);
    }




 // Create seller
 public Mono<Seller> createSeller(Seller seller) {

     // Reset empty ID so MongoDB generates a new ID
     if (seller.getId() == null || seller.getId().isBlank()) {
         seller.setId(null);
     }

     return sellerRepository.findByEmail(seller.getEmail())
             .flatMap(existingSeller -> Mono.<Seller>error(
                     new ResponseStatusException(
                             HttpStatus.CONFLICT,
                             "A seller with this email already exists"
                     )
             ))
             .switchIfEmpty(Mono.defer(() -> sellerRepository.save(seller)));
 }



    // Update seller

public Mono<Seller> updateSeller(String id, Seller seller) {
    return getSellerById(id)
            .flatMap(existingSeller ->
                sellerRepository.findByEmail(seller.getEmail())
                    .filter(foundSeller ->
                        !foundSeller.getId().equals(id)
                    )
                    .flatMap(foundSeller -> Mono.<Seller>error(
                        new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Another seller already uses this email"
                        )
                    ))
                    .switchIfEmpty(Mono.defer(() -> {
                        existingSeller.setName(seller.getName());
                        existingSeller.setBusinessName(seller.getBusinessName());
                        existingSeller.setEmail(seller.getEmail());
                        existingSeller.setPhone(seller.getPhone());
                        existingSeller.setBusinessAddress(
                            seller.getBusinessAddress()
                        );
                        existingSeller.setStatus(seller.getStatus());

                        return sellerRepository.save(existingSeller);
                    }))
            );
}


    // Delete seller
    public Mono<Void> deleteSeller(String id) {
        return getSellerById(id)
                .flatMap(seller -> sellerRepository.delete(seller));
    }
}
