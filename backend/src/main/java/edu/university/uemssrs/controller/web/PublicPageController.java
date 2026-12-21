package edu.university.uemssrs.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves public informational website pages.
 */
@Controller
public class PublicPageController {

    @GetMapping({"/", "/home"})
    public String home() {
        return "public/home";
    }

    @GetMapping("/about")
    public String about() {
        return "public/about";
    }
}
