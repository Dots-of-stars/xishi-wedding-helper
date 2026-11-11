package com.xishi.helper.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping({"/", "/welcome"})
    public String welcome() {
        return "welcome";
    }

    @GetMapping("/select-role")
    public String selectRole() {
        return "index";
    }

    @GetMapping("/index.html")
    public String legacyIndex() {
        return "redirect:/select-role";
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "dashboard";
    }

    @GetMapping("/chat")
    public String chat() {
        return "redirect:/dashboard";
    }
}
