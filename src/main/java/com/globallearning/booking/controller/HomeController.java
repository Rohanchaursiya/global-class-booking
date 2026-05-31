package com.globallearning.booking.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
public class HomeController {

    @GetMapping("/")
    public Map<String, Object> home() {
        return Map.of(
                "status", "UP",
                "message", "Global Class Booking API is running",
                "swagger", "/swagger-ui/index.html",
                "timestamp", Instant.now()
        );
    }
}
