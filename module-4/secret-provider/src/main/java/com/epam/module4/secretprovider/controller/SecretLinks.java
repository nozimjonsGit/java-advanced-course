package com.epam.module4.secretprovider.controller;

import com.epam.module4.secretprovider.config.SecretProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Builds the links that open secrets, from {@link SecretProperties#baseUrl()} when it is set.
 */
@Component
public class SecretLinks {

    private final SecretProperties properties;

    public SecretLinks(SecretProperties properties) {
        this.properties = properties;
    }

    public String linkTo(String token) {
        UriComponentsBuilder base = properties.baseUrl() == null
                ? ServletUriComponentsBuilder.fromCurrentContextPath()
                : UriComponentsBuilder.fromUri(properties.baseUrl());
        return base.path("/secrets/{token}").buildAndExpand(token).toUriString();
    }
}
