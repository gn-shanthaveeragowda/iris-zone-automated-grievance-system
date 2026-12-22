package com.iriszone.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class HomeController {
    @GetMapping("/")
    String home() {
        return "index";
    }

    // Any HTTP method: Spring Security forwards failed POSTs (e.g. bad CSRF token) here.
    @RequestMapping("/access-denied")
    String denied(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return "error/access-denied";
    }
}
