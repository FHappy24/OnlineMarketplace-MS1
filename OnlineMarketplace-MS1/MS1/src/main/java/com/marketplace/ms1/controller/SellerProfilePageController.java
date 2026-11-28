
package com.marketplace.ms1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.server.ResponseStatusException;

import com.marketplace.ms1.repository.UserAccountRepository;
import com.marketplace.ms1.service.SellerService;

@Controller
public class SellerProfilePageController {

    private final SellerService sellerService;
    private final UserAccountRepository userAccountRepository;

    public SellerProfilePageController(
            SellerService sellerService,
            UserAccountRepository userAccountRepository) {

        this.sellerService = sellerService;
        this.userAccountRepository = userAccountRepository;
    }

    @GetMapping("/seller/profile")
    public reactor.core.publisher.Mono<String> myProfilePage(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        return userAccountRepository.findByEmail(userDetails.getUsername())
                .switchIfEmpty(reactor.core.publisher.Mono.error(
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User account not found")))
                .flatMap(account -> {

                    if (account.getSellerId() == null
                            || account.getSellerId().isBlank()) {
                        return reactor.core.publisher.Mono.error(
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "No seller profile is linked"));
                    }

                    return sellerService.getSellerById(account.getSellerId());
                })
                .map(seller -> {
                    model.addAttribute("seller", seller);
                    return "seller-profile";
                });
    }
}
