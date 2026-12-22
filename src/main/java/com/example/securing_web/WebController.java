package com.example.securing_web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {

    @Value("${app.login-path}")
    private String loginPath;

    @GetMapping({"/", "/home"})
    public String home() {
        return "redirect:/impianti";
    }

    @GetMapping("${app.login-path}")
    public String login(Model model) {
        model.addAttribute("loginPath", loginPath);
        return "login";
    }



}


