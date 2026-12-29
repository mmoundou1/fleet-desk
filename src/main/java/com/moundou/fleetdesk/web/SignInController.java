package com.moundou.fleetdesk.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@Controller
class SignInController {

    private static final String FAILED = "Sign-in didn't work. Please try again.";

    private static final Map<String, String> REFUSALS = Map.of(
            "email_not_verified", "Google hasn't verified this email address, so it can't be used to sign in.",
            "not_registered", "This account isn't registered. Ask a system administrator to add it.",
            "deactivated", "This account is no longer active. Ask a system administrator if you need access.");

    @GetMapping("/login")
    String login(@RequestParam(required = false) String refused,
                 @RequestParam(required = false) String failed,
                 @RequestParam(required = false) String signedOut,
                 Model model) {
        if (refused != null) {
            model.addAttribute("message", REFUSALS.getOrDefault(refused, FAILED));
        } else if (failed != null) {
            model.addAttribute("message", FAILED);
        } else if (signedOut != null) {
            model.addAttribute("message", "You're signed out.");
        }
        return "login";
    }
}
