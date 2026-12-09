/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * ProductPageController.java
 * Thymeleaf pages for product management in Microservice 1:
 *
 *   GET  /products                        list all products, with search by name/category
 *                                          and filter by seller (?name=&category=&sellerId=)
 *   GET  /products/new                    form to add a product for a seller
 *   GET  /products/{id}                   product details
 *   GET  /products/edit/{id}              form to edit a product
 *   POST /products/save                   save a new or edited product
 *   POST /products/delete/{id}            delete a product
 *   POST /products/{id}/quantity          update the quantity only
 *   POST /products/{id}/status            update the status only
 */
package com.marketplace.ms1.controller;

import com.marketplace.ms1.model.Category;
import com.marketplace.ms1.model.Product;
import com.marketplace.ms1.model.ProductStatus;
import com.marketplace.ms1.model.Seller;
import com.marketplace.ms1.service.ProductService;
import com.marketplace.ms1.service.SellerService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/products")
public class ProductPageController {

    private final ProductService productService;
    private final SellerService sellerService;

    public ProductPageController(ProductService productService, SellerService sellerService) {
        this.productService = productService;
        this.sellerService = sellerService;
    }

    /**
     * Lists products. With no filters it shows every product.
     * name/category search products; sellerId shows one seller's products.
     * Also shows the low-stock alert box.
     */
    @GetMapping
    public Mono<String> showProducts(@RequestParam(required = false) String name,
                                     @RequestParam(required = false) Category category,
                                     @RequestParam(required = false) String sellerId,
                                     @RequestParam(required = false) String view,
                                     Model model) {

        Flux<Product> products = StringUtils.hasText(sellerId)
                ? productService.getProductsBySeller(sellerId)
                : productService.searchProducts(name, category);

        model.addAttribute("name", name);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedSellerId", sellerId);
        // Which menu item to highlight in the sidebar
        model.addAttribute("activeNav", "by-seller".equals(view) ? "by-seller" : "products");
        model.addAttribute("lowStockThreshold", ProductService.DEFAULT_LOW_STOCK_THRESHOLD);

        return Mono.zip(
                        products.collectList(),
                        sellerService.getAllSellers().collectList(),
                        productService.getLowStockProducts(ProductService.DEFAULT_LOW_STOCK_THRESHOLD).collectList())
                .map(result -> {
                    model.addAttribute("products", result.getT1());
                    model.addAttribute("sellers", result.getT2());
                    model.addAttribute("sellerNames", sellerNameMap(result.getT2()));
                    model.addAttribute("lowStockProducts", result.getT3());
                    model.addAttribute("categories", Category.values());
                    return "products";
                });
    }

    /** Shows the empty form for a new product. */
    @GetMapping("/new")
    public Mono<String> showNewProductForm(Model model) {
        model.addAttribute("product", new Product());
        return addFormOptions(model).thenReturn("product-form");
    }

    /** Shows one product's details, with quick forms to update quantity and status. */
    @GetMapping("/{id}")
    public Mono<String> showProductDetails(@PathVariable String id, Model model) {
        return productService.getProductById(id)
                .flatMap(product -> sellerService.getSellerById(product.getSellerId())
                        .map(Seller::getBusinessName)
                        .onErrorReturn("Unknown seller")
                        .map(sellerName -> {
                            model.addAttribute("product", product);
                            model.addAttribute("sellerName", sellerName);
                            model.addAttribute("statuses", ProductStatus.values());
                            return "product-details";
                        }));
    }

    /** Shows the form filled in with an existing product, for editing. */
    @GetMapping("/edit/{id}")
    public Mono<String> showEditProductForm(@PathVariable String id, Model model) {
        return productService.getProductById(id)
                .flatMap(product -> {
                    model.addAttribute("product", product);
                    return addFormOptions(model).thenReturn("product-form");
                });
    }

    /**
     * Saves a new product, or updates it if the form has an ID.
     * Validation errors, and service errors such as an unknown seller,
     * send the user back to the form with a message.
     */
    @PostMapping("/save")
    public Mono<String> saveProduct(@Valid @ModelAttribute("product") Product product,
                                    BindingResult bindingResult,
                                    Model model) {

        if (bindingResult.hasErrors()) {
            return addFormOptions(model).thenReturn("product-form");
        }

        Mono<Product> saved = StringUtils.hasText(product.getId())
                ? productService.updateProduct(product.getId(), product)
                : productService.createProduct(product);

        return saved
                .map(p -> "redirect:/products/" + p.getId())
                .onErrorResume(ResponseStatusException.class, error -> {
                    model.addAttribute("errorMessage", error.getReason());
                    return addFormOptions(model).thenReturn("product-form");
                });
    }

    /** Deletes a product and goes back to the list. */
    @PostMapping("/delete/{id}")
    public Mono<String> deleteProduct(@PathVariable String id) {
        return productService.deleteProduct(id)
                .thenReturn("redirect:/products");
    }

    /**
     * Updates only the quantity from the details page.
     * In WebFlux, @RequestParam only reads the URL, so the submitted form
     * value is read from the request's form data instead.
     */
    @PostMapping("/{id}/quantity")
    public Mono<String> updateQuantity(@PathVariable String id,
                                       ServerWebExchange exchange,
                                       Model model) {
        return exchange.getFormData()
                .flatMap(form -> {
                    int quantity;
                    try {
                        quantity = Integer.parseInt(form.getFirst("quantity"));
                    } catch (NumberFormatException | NullPointerException e) {
                        return showDetailsWithError(id, "Please enter a whole number for the quantity", model);
                    }
                    return productService.updateQuantity(id, quantity)
                            .thenReturn("redirect:/products/" + id)
                            .onErrorResume(ResponseStatusException.class,
                                    error -> showDetailsWithError(id, error.getReason(), model));
                });
    }

    /** Updates only the status from the details page (reads the form data, like updateQuantity). */
    @PostMapping("/{id}/status")
    public Mono<String> updateStatus(@PathVariable String id,
                                     ServerWebExchange exchange,
                                     Model model) {
        return exchange.getFormData()
                .flatMap(form -> {
                    ProductStatus status;
                    try {
                        status = ProductStatus.valueOf(form.getFirst("status"));
                    } catch (IllegalArgumentException | NullPointerException e) {
                        return showDetailsWithError(id, "Please choose a valid status", model);
                    }
                    return productService.updateStatus(id, status)
                            .thenReturn("redirect:/products/" + id)
                            .onErrorResume(ResponseStatusException.class,
                                    error -> showDetailsWithError(id, error.getReason(), model));
                });
    }

    // ---------- Helpers ----------

    /** Adds the seller, category and status drop-down options the form needs. */
    private Mono<Void> addFormOptions(Model model) {
        return sellerService.getAllSellers()
                .collectList()
                .doOnNext(sellers -> {
                    model.addAttribute("sellers", sellers);
                    model.addAttribute("categories", Category.values());
                    model.addAttribute("statuses", ProductStatus.values());
                })
                .then();
    }

    /** Re-shows the details page with an error message (e.g. a negative quantity). */
    private Mono<String> showDetailsWithError(String id, String message, Model model) {
        model.addAttribute("errorMessage", message);
        return showProductDetails(id, model);
    }

    /** Maps each seller ID to its business name, so the list can show names instead of IDs. */
    private Map<String, String> sellerNameMap(List<Seller> sellers) {
        Map<String, String> names = new HashMap<>();
        for (Seller seller : sellers) {
            names.put(seller.getId(), seller.getBusinessName());
        }
        return names;
    }
}