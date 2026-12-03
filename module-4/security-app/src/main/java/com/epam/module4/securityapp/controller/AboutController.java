package com.epam.module4.securityapp.controller;

import com.epam.module4.securityapp.dto.AboutResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AboutController {

    private static final AboutResponse ABOUT = new AboutResponse(
            "security-app",
            "Spring MVC application that shows Spring Security with email and password logins");

    @GetMapping("/about")
    public AboutResponse about() {
        return ABOUT;
    }
}
