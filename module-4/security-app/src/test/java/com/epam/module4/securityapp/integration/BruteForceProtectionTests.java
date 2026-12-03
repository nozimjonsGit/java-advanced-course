package com.epam.module4.securityapp.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epam.module4.securityapp.TestcontainersConfiguration;
import com.epam.module4.securityapp.entity.AppUser;
import com.epam.module4.securityapp.entity.Permission;
import com.epam.module4.securityapp.repository.AppUserRepository;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Logs in through the login page and HTTP Basic. Each test uses its own email, because blocks are
 * kept for the life of the application context, which the test classes share.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class BruteForceProtectionTests {

    private static final String PASSWORD = "correct-password";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository repository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String email;

    @BeforeEach
    void createUser() {
        email = "user-" + UUID.randomUUID() + "@example.com";
        repository.save(new AppUser(email, passwordEncoder.encode(PASSWORD), Set.of(Permission.VIEW_INFO)));
    }

    @Test
    void blocksEmailAfterThreeFailedLogins() throws Exception {
        logIn(email, "wrong").andExpect(redirectedUrl("/login?error"));
        logIn(email, "wrong").andExpect(redirectedUrl("/login?error"));
        logIn(email, "wrong").andExpect(redirectedUrl("/login?blocked"));

        logIn(email, PASSWORD)
                .andExpect(redirectedUrl("/login?blocked"))
                .andExpect(unauthenticated());
    }

    @Test
    void doesNotBlockAfterTwoFailedLogins() throws Exception {
        logIn(email, "wrong");
        logIn(email, "wrong");

        logIn(email, PASSWORD).andExpect(authenticated());
    }

    @Test
    void successfulLoginResetsFailures() throws Exception {
        logIn(email, "wrong");
        logIn(email, "wrong");
        logIn(email, PASSWORD).andExpect(authenticated());
        logIn(email, "wrong");
        logIn(email, "wrong");

        logIn(email, PASSWORD).andExpect(authenticated());
    }

    @Test
    void blockedEmailCannotUseHttpBasic() throws Exception {
        for (int i = 0; i < 3; i++) {
            logIn(email, "wrong");
        }

        mockMvc.perform(get("/info").with(httpBasic(email, PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void failedHttpBasicLoginsBlockFormLogin() throws Exception {
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(get("/info").with(httpBasic(email, "wrong")));
        }

        logIn(email, PASSWORD).andExpect(redirectedUrl("/login?blocked"));
    }

    @Test
    void blocksUnknownEmailLikeKnownOne() throws Exception {
        String unknownEmail = "unknown-" + UUID.randomUUID() + "@example.com";
        logIn(unknownEmail, "wrong").andExpect(redirectedUrl("/login?error"));
        logIn(unknownEmail, "wrong").andExpect(redirectedUrl("/login?error"));
        logIn(unknownEmail, "wrong").andExpect(redirectedUrl("/login?blocked"));
    }

    @Test
    void listsBlockedEmail() throws Exception {
        for (int i = 0; i < 3; i++) {
            logIn(email, "wrong");
        }

        mockMvc.perform(get("/admin/blocked-users").with(httpBasic("admin@example.com", "admin-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == '%s')].blockedUntil", email).isNotEmpty());
    }

    private ResultActions logIn(String email, String password) throws Exception {
        return mockMvc.perform(formLogin("/login").userParameter("email").user(email).password(password));
    }
}
