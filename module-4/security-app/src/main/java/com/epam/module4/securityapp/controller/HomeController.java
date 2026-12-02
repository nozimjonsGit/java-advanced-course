package com.epam.module4.securityapp.controller;

import com.epam.module4.securityapp.entity.Permission;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The page users land on after logging in.
 */
@Controller
public class HomeController {

    /** Spring Security adds authorities of its own, such as how the user logged in. */
    private static final Set<String> PERMISSIONS = Arrays.stream(Permission.values())
            .map(Permission::name)
            .collect(Collectors.toUnmodifiableSet());

    @GetMapping("/")
    public String home(Authentication authentication, Model model) {
        List<String> permissions = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(PERMISSIONS::contains)
                .sorted()
                .toList();
        model.addAttribute("email", authentication.getName());
        model.addAttribute("permissions", permissions);
        return "home";
    }
}
