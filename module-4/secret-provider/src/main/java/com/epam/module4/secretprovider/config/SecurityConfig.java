package com.epam.module4.secretprovider.config;

import com.epam.module4.secretprovider.entity.Permission;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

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
                        .requestMatchers(LOGIN_PAGE, "/css/**", "/error", "/actuator/health/**").permitAll()
                        // Users without the permission can still log out
                        .requestMatchers("/logout").authenticated()
                        .anyRequest().hasAuthority(Permission.STANDARD.name()))
                .formLogin(login -> login
                        .loginPage(LOGIN_PAGE)
                        .usernameParameter("email"))
                .logout(logout -> logout.logoutSuccessUrl(LOGIN_PAGE + "?logout"))
                // The token in a secret's link must not leak to other sites through the Referer header
                .headers(headers -> headers.referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.NO_REFERRER)))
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
