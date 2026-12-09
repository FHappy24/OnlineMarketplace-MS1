/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Authors: Farzana Happy (301340971) - login and dashboard pages
 *          Fatima Dabbous (301368242) - login error / logout messages
 * Submission date: December 14, 2026
 *
 * AuthPageController.java
 * Shows the login page and the role-based dashboard.
 */
package com.marketplace.ms1.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

@Controller
public class AuthPageController {

    // Shows the login page. Spring Security adds ?error after a failed login
    // and ?logout after logging out (with no value after them), so we check
    // whether each name is in the URL and pass true/false to the page.
    @GetMapping("/login")
    public String loginPage(ServerWebExchange exchange, Model model) {

        var params = exchange.getRequest().getQueryParams();
        model.addAttribute("loginError", params.containsKey("error"));
        model.addAttribute("loggedOut", params.containsKey("logout"));
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboardPage(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        boolean isSeller = userDetails.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_SELLER"));

        boolean isCustomer = userDetails.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_CUSTOMER"));

        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("isSeller", isSeller);
        model.addAttribute("isCustomer", isCustomer);

        return "dashboard";
    }
}