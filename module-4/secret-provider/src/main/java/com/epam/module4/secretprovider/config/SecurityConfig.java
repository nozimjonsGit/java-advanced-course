package com.epam.module4.secretprovider.config;

import com.epam.module4.secretprovider.entity.Permission;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Users log in with their email and password. Senders and recipients alike need the
 * {@link Permission#STANDARD} permission.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    public static final String LOGIN_PAGE = "/login";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(LOGIN_PAGE, "/css/**", "/error").permitAll()
                        // Users without the permission can still log out
                        .requestMatchers("/logout").authenticated()
                        .anyRequest().hasAuthority(Permission.STANDARD.name()))
                .formLogin(login -> login
                        .loginPage(LOGIN_PAGE)
                        .usernameParameter("email"))
                .logout(logout -> logout.logoutSuccessUrl(LOGIN_PAGE + "?logout"))
                .build();
    }

    /**
     * Hashes new passwords with bcrypt, which adds a random salt to each one.
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
