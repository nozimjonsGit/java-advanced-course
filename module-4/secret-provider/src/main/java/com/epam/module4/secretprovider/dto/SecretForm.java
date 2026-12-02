package com.epam.module4.secretprovider.dto;

import com.epam.module4.secretprovider.entity.Secret;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SecretForm(
        @NotBlank(message = "Enter a secret")
        @Size(max = Secret.MAX_CONTENT_LENGTH, message = "The secret can have at most {max} characters")
        String content) {

    public static SecretForm empty() {
        return new SecretForm("");
    }
}
