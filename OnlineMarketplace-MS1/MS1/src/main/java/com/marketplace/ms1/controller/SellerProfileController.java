
package com.marketplace.ms1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.marketplace.ms1.model.Seller;
import com.marketplace.ms1.repository.UserAccountRepository;
import com.marketplace.ms1.service.SellerService;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/seller/profile")
public class SellerProfileController {

    private final SellerService sellerService;
    private final UserAccountRepository userAccountRepository;

    public SellerProfileController(
            SellerService sellerService,
            UserAccountRepository userAccountRepository) {

        this.sellerService = sellerService;
        this.userAccountRepository = userAccountRepository;
    }

    // Get the profile belonging to the logged-in seller
    @GetMapping
    public Mono<Seller> getMyProfile(
            @AuthenticationPrincipal UserDetails userDetails) {

        return userAccountRepository.findByEmail(userDetails.getUsername())
                .switchIfEmpty(Mono.error(
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User account not found")))
                .flatMap(account -> {

                    if (account.getSellerId() == null
                            || account.getSellerId().isBlank()) {

                        return Mono.error(
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "No seller profile is linked to this account"));
                    }

                    return sellerService.getSellerById(account.getSellerId());
                });
    }
}
