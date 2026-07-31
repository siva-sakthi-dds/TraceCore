package com.tracecore.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the Thymeleaf page shells only. All data on each page is loaded
 * client-side via the vanilla-JS files in static/js against the REST API
 * below /api/v1/** — this controller carries no business logic, consistent
 * with Section 4.2's HTTP-boundary-only rule for the controller package.
 */
@Controller
public class ViewController {

    @GetMapping("/")
    public String root() {
        return "dashboard";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "dashboard";
    }

    @GetMapping("/deploys/{id}")
    public String deployDetail() {
        return "deploy-detail";
    }

    @GetMapping("/incidents")
    public String incidents() {
        return "incidents";
    }

    @GetMapping("/admin")
    public String admin() {
        return "admin";
    }
}
