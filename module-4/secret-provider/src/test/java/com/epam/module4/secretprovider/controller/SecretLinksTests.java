package com.epam.module4.secretprovider.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.epam.module4.secretprovider.config.SecretProperties;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

class SecretLinksTests {

    private static final Duration DAY = Duration.ofDays(1);

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void startsLinkWithBaseUrl() {
        givenRequestTo("attacker.example.com");
        SecretLinks links = new SecretLinks(
                new SecretProperties(DAY, DAY, URI.create("https://secrets.example.com")));

        assertThat(links.linkTo("abc")).isEqualTo("https://secrets.example.com/secrets/abc");
    }

    @Test
    void startsLinkWithAddressOfRequestWithoutBaseUrl() {
        givenRequestTo("localhost");
        SecretLinks links = new SecretLinks(new SecretProperties(DAY, DAY, null));

        assertThat(links.linkTo("abc")).isEqualTo("http://localhost:8081/secrets/abc");
    }

    private static void givenRequestTo(String host) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServerName(host);
        request.setServerPort(8081);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
}
