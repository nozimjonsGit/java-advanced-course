package com.epam.module4.secretprovider.config;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param ttl             how long a secret waits to be opened before it is deleted
 * @param cleanupInterval how often to delete the secrets that were never opened in time
 * @param baseUrl         the address that links to secrets start with, such as
 *                        {@code https://secrets.example.com}. When not set, links use the address
 *                        of the request, which a client can change with its {@code Host} header
 */
@ConfigurationProperties("app.secrets")
public record SecretProperties(
        @DefaultValue("7d") Duration ttl,
        @DefaultValue("1h") Duration cleanupInterval,
        URI baseUrl) {

    public SecretProperties {
        requirePositive("app.secrets.ttl", ttl);
        requirePositive("app.secrets.cleanup-interval", cleanupInterval);
        if (baseUrl != null && !("http".equals(baseUrl.getScheme()) || "https".equals(baseUrl.getScheme()))) {
            throw new IllegalArgumentException(
                    "app.secrets.base-url must be an http or https URL, but is " + baseUrl);
        }
    }

    private static void requirePositive(String name, Duration value) {
        if (value.isNegative() || value.isZero()) {
            throw new IllegalArgumentException(name + " must be positive, but is " + value);
        }
    }
}
