
package com.marketplace.ms1.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.marketplace.ms1.model.Seller;
import com.marketplace.ms1.service.SellerService;

import jakarta.validation.Valid;
import reactor.core.publisher.Mono;

@Controller
@RequestMapping("/sellers")
public class SellerPageController {

    private final SellerService sellerService;

    public SellerPageController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    // Display all sellers
    @GetMapping
    public Mono<String> showSellers(Model model) {
        return sellerService.getAllSellers()
                .collectList()
                .map(sellers -> {
                    model.addAttribute("sellers", sellers);
                    return "sellers";
                });
    }

    // Display new seller form
    @GetMapping("/new")
    public String showNewSellerForm(Model model) {
        model.addAttribute("seller", new Seller());
        return "seller-form";
    }

    // Display seller details
    @GetMapping("/view/{id}")
    public Mono<String> showSellerDetails(
            @PathVariable String id, Model model) {

        return sellerService.getSellerById(id)
                .map(seller -> {
                    model.addAttribute("seller", seller);
                    return "seller-details";
                });
    }

    // Display edit seller form
    @GetMapping("/edit/{id}")
    public Mono<String> showEditSellerForm(
            @PathVariable String id, Model model) {

        return sellerService.getSellerById(id)
                .map(seller -> {
                    model.addAttribute("seller", seller);
                    return "seller-form";
                });
    }

    // Save new seller or update existing seller
    @PostMapping("/save")
    public Mono<String> saveSeller(
            @Valid @ModelAttribute("seller") Seller seller,
            BindingResult bindingResult) {

        if (bindingResult.hasErrors()) {
            return Mono.just("seller-form");
        }

        if (seller.getId() != null && !seller.getId().isBlank()) {
            return sellerService.updateSeller(seller.getId(), seller)
                    .thenReturn("redirect:/sellers");
        }

        return sellerService.createSeller(seller)
                .thenReturn("redirect:/sellers");
    }

    // Delete seller
    @PostMapping("/delete/{id}")
    public Mono<String> deleteSeller(@PathVariable String id) {
        return sellerService.deleteSeller(id)
                .thenReturn("redirect:/sellers");
    }
}
