package com.epam.module4.securityapp.config;

import com.epam.module4.securityapp.entity.Permission;
import com.epam.module4.securityapp.repository.AppUserRepository;
import com.epam.module4.securityapp.security.BlockedEmailAuthenticationProvider;
import com.epam.module4.securityapp.service.AppUserDetailsService;
import com.epam.module4.securityapp.service.LoginAttemptService;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationEventPublisher;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.DefaultAuthenticationEventPublisher;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.ExceptionMappingAuthenticationFailureHandler;

/**
 * Users log in with their email and password, on the login page or with HTTP Basic. Each endpoint
 * needs the permission named after it, except the public ones.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    public static final String LOGIN_PAGE = "/login";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/about", LOGIN_PAGE, "/css/**", "/error").permitAll()
                        .requestMatchers("/info").hasAuthority(Permission.VIEW_INFO.name())
                        .requestMatchers("/admin/**").hasAuthority(Permission.VIEW_ADMIN.name())
                        .anyRequest().authenticated())
                .formLogin(login -> login
                        .loginPage(LOGIN_PAGE)
                        .usernameParameter("email")
                        .failureHandler(loginFailureHandler()))
                .logout(logout -> logout.logoutSuccessUrl(LOGIN_PAGE + "?logout"))
                .httpBasic(Customizer.withDefaults())
                .build();
    }

    /**
     * Checks the email and password, unless the email is blocked. As the only authentication
     * provider bean, it is the one that Spring Security uses for every login.
     */
    @Bean
    AuthenticationProvider authenticationProvider(
            AppUserRepository users, PasswordEncoder passwordEncoder, LoginAttemptService loginAttempts) {
        DaoAuthenticationProvider passwordCheck = new DaoAuthenticationProvider(new AppUserDetailsService(users));
        passwordCheck.setPasswordEncoder(passwordEncoder);
        return new BlockedEmailAuthenticationProvider(passwordCheck, loginAttempts);
    }

    /**
     * Publishes the outcome of each login for
     * {@link com.epam.module4.securityapp.security.LoginAttemptListener}.
     */
    @Bean
    AuthenticationEventPublisher authenticationEventPublisher(ApplicationEventPublisher publisher) {
        return new DefaultAuthenticationEventPublisher(publisher);
    }

    /**
     * Hashes new passwords with bcrypt, which adds a random salt to each one. The {@code {bcrypt}}
     * prefix on stored hashes lets a stronger algorithm be introduced later.
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    private static AuthenticationFailureHandler loginFailureHandler() {
        ExceptionMappingAuthenticationFailureHandler handler = new ExceptionMappingAuthenticationFailureHandler();
        handler.setExceptionMappings(Map.of(LockedException.class.getName(), LOGIN_PAGE + "?blocked"));
        handler.setDefaultFailureUrl(LOGIN_PAGE + "?error");
        return handler;
    }
}
