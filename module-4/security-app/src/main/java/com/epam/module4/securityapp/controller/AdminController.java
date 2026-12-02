package com.epam.module4.securityapp.controller;

import com.epam.module4.securityapp.dto.AdminResponse;
import com.epam.module4.securityapp.dto.BlockedUserResponse;
import com.epam.module4.securityapp.service.LoginAttemptService;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final LoginAttemptService loginAttempts;

    public AdminController(LoginAttemptService loginAttempts) {
        this.loginAttempts = loginAttempts;
    }

    @GetMapping
    public AdminResponse admin(Principal principal) {
        return new AdminResponse("Welcome to the admin area", principal.getName());
    }

    @GetMapping("/blocked-users")
    public List<BlockedUserResponse> blockedUsers() {
        return loginAttempts.blockedUsers();
    }
}
