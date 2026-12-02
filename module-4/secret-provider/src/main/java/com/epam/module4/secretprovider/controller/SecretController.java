package com.epam.module4.secretprovider.controller;

import com.epam.module4.secretprovider.dto.SecretForm;
import com.epam.module4.secretprovider.exception.SecretNotFoundException;
import com.epam.module4.secretprovider.service.SecretService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * The sender writes a secret and gets a link. The recipient opens the link and confirms, and only
 * then sees the secret, so that a link preview or prefetch cannot use up the link.
 */
@Controller
public class SecretController {

    static final String LINK_ATTRIBUTE = "link";

    private final SecretService secretService;

    public SecretController(SecretService secretService) {
        this.secretService = secretService;
    }

    @GetMapping("/")
    public String form(Model model) {
        model.addAttribute("secretForm", SecretForm.empty());
        return "secret-form";
    }

    @PostMapping("/secrets")
    public String create(
            @Valid @ModelAttribute SecretForm secretForm,
            BindingResult bindingResult,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "secret-form";
        }
        String token = secretService.create(secretForm.content(), principal.getName());
        redirectAttributes.addFlashAttribute(LINK_ATTRIBUTE, linkTo(token));
        return "redirect:/secrets/created";
    }

    /**
     * Shows the link once, after the redirect that follows creating the secret.
     */
    @GetMapping("/secrets/created")
    public String created(Model model) {
        return model.containsAttribute(LINK_ATTRIBUTE) ? "secret-created" : "redirect:/";
    }

    @GetMapping("/secrets/{token}")
    public String confirm(@PathVariable String token, Model model) {
        if (!secretService.exists(token)) {
            throw new SecretNotFoundException();
        }
        model.addAttribute("token", token);
        return "secret-confirm";
    }

    @PostMapping("/secrets/{token}")
    public String open(@PathVariable String token, Principal principal, Model model) {
        model.addAttribute("content", secretService.open(token, principal.getName()));
        return "secret";
    }

    private static String linkTo(String token) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/secrets/{token}")
                .buildAndExpand(token)
                .toUriString();
    }
}
