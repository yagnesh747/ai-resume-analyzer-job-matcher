package com.resumeanalyzer.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the multi-page Thymeleaf dashboard views.
 */
@Controller
public class PageController {

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("activePage", "home");
        return "index";
    }

    @GetMapping("/analyze")
    public String analyze(Model model) {
        model.addAttribute("activePage", "analyze");
        return "analyze";
    }

    @GetMapping("/results")
    public String results(Model model) {
        model.addAttribute("activePage", "results");
        return "results";
    }

    @GetMapping("/history")
    public String history(Model model) {
        model.addAttribute("activePage", "history");
        return "history";
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("activePage", "about");
        return "about";
    }
}

