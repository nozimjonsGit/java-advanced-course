package com.epam.module4.secretprovider.config;

import com.epam.module4.secretprovider.entity.Permission;
import java.util.List;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param seedUsers users to create on startup when they do not exist yet
 */
@ConfigurationProperties("app.security")
public record SecurityProperties(@DefaultValue List<SeedUser> seedUsers) {

    public record SeedUser(String email, String password, Set<Permission> permissions) {

        public SeedUser {
            permissions = permissions == null ? Set.of() : Set.copyOf(permissions);
        }
    }
}
