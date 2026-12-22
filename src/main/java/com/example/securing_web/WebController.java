package com.example.securing_web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {

    @GetMapping({"/", "/home"})
    public String home() {
        return "redirect:/impianti";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }



}


