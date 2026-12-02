package com.epam.module4.securityapp.controller;

import com.epam.module4.securityapp.config.LoginAttemptProperties;
import com.epam.module4.securityapp.config.SecurityConfig;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Shows the login and logout pages. Spring Security handles the forms they submit.
 */
@Controller
public class LoginController {

    private final LoginAttemptProperties loginAttempts;

    public LoginController(LoginAttemptProperties loginAttempts) {
        this.loginAttempts = loginAttempts;
    }

    @GetMapping(SecurityConfig.LOGIN_PAGE)
    public String login(Model model) {
        model.addAttribute("blockDuration", DurationText.of(loginAttempts.blockDuration()));
        return "login";
    }

    @GetMapping("/logout")
    public String logout() {
        return "logout";
    }
}
