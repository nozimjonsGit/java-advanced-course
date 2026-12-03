package com.epam.module4.secretprovider.controller;

import com.epam.module4.secretprovider.config.SecurityConfig;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Shows the login and logout pages. Spring Security handles the forms they submit.
 */
@Controller
public class LoginController {

    @GetMapping(SecurityConfig.LOGIN_PAGE)
    public String login() {
        return "login";
    }

    @GetMapping("/logout")
    public String logout() {
        return "logout";
    }
}
