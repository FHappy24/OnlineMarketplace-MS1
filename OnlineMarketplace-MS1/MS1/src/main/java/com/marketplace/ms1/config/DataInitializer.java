
package com.marketplace.ms1.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.marketplace.ms1.model.UserAccount;
import com.marketplace.ms1.repository.UserAccountRepository;
import com.marketplace.ms1.repository.SellerRepository;

import reactor.core.publisher.Mono;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner initializeAccounts(
            UserAccountRepository userAccountRepository,
            SellerRepository sellerRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            // Create ADMIN account if it does not exist
            userAccountRepository.findByEmail("admin@marketplace.com")
                    .switchIfEmpty(Mono.defer(() -> {

                        UserAccount admin = new UserAccount(
                                "admin@marketplace.com",
                                passwordEncoder.encode("Admin@123"),
                                "ADMIN"
                        );

                        return userAccountRepository.save(admin);
                    }))
                    .block();

            // Create or link Sarah's SELLER account
            initializeSellerAccount(
                    "sarah@gmail.com",
                    "Seller@123",
                    userAccountRepository,
                    sellerRepository,
                    passwordEncoder
            ).block();

            // Create or link Michael's SELLER account
            initializeSellerAccount(
                    "michael@brown.com",
                    "Seller@123",
                    userAccountRepository,
                    sellerRepository,
                    passwordEncoder
            ).block();
        };
    }

    private Mono<Void> initializeSellerAccount(
            String email,
            String defaultPassword,
            UserAccountRepository userAccountRepository,
            SellerRepository sellerRepository,
            PasswordEncoder passwordEncoder) {

        return sellerRepository.findByEmail(email)

                .flatMap(seller ->
                        userAccountRepository.findByEmail(email)

                                .flatMap(existingAccount -> {

                                    existingAccount.setRole("SELLER");
                                    existingAccount.setSellerId(seller.getId());

                                    return userAccountRepository.save(existingAccount);
                                })

                                .switchIfEmpty(Mono.defer(() -> {

                                    UserAccount sellerAccount = new UserAccount(
                                            email,
                                            passwordEncoder.encode(defaultPassword),
                                            "SELLER"
                                    );

                                    sellerAccount.setSellerId(seller.getId());

                                    return userAccountRepository.save(sellerAccount);
                                }))
                )

                .then();
    }
}
