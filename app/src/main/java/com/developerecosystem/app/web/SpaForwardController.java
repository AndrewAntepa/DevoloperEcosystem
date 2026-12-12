package com.developerecosystem.app.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaForwardController {

    @GetMapping({"/login", "/register", "/app", "/app/**"})
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
