package com.safeshare.controller;

import com.safeshare.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    @Autowired
    private UserService userService;

    @GetMapping("/register")
    public String registerPage() {
        return "register.html";
    }

    @PostMapping("/auth/register")
    public String registerUser(@RequestParam String username, @RequestParam String password) {
        try {
            userService.registerUser(username, password);
            return "redirect:/login.html?registered=true";
        } catch (RuntimeException e) {
            // If user already exists, redirect to login instead of showing an error
            if (e.getMessage() != null && e.getMessage().contains("already exists")) {
                return "redirect:/login.html?existing=true";
            }
            return "redirect:/register.html?error=" + e.getMessage();
        }
    }
}
