package com.example.travelplanner.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PageController {

    @GetMapping("/")
    public String home() {
        return "main";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/signup")
    public String signup() {
        return "signup";
    }
    @GetMapping("/mytrips")
    public String myTrips() {
        return "mytrips";
    }

    @GetMapping("/newtrip")
    public String newTrip() {
        return "newtrip";
    }

    @GetMapping("/profile")
    public String profile() {
        return "profile";
    }
    @GetMapping("/trips/{id}/view")
    public String tripDetails() {
        return "trip-details";
    }

    @GetMapping("/verify-email")
    public String verifyEmailPage(
            @RequestParam(defaultValue = "success") String status,
            @RequestParam(required = false) String message,
            Model model) {
        model.addAttribute("status", status);
        model.addAttribute("message", message);
        return "verify-email";
    }
}
