package com.epam.module4.securityapp.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epam.module4.securityapp.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class LoginPageTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void loginPageAsksForEmailAndPassword() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"email\"")))
                .andExpect(content().string(containsString("name=\"password\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    void loginPageExplainsBlock() throws Exception {
        mockMvc.perform(get("/login").param("blocked", ""))
                .andExpect(content().string(containsString("This email is blocked for 5 minutes.")));
    }

    @Test
    void logsInWithEmailAndPassword() throws Exception {
        mockMvc.perform(formLogin("/login").userParameter("email")
                        .user("reader@example.com").password("reader-password"))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated()
                        .withUsername("reader@example.com")
                        .withAuthentication(authentication -> assertThat(authentication.getAuthorities())
                                .extracting(GrantedAuthority::getAuthority)
                                .contains("VIEW_INFO")
                                .doesNotContain("VIEW_ADMIN")));
    }

    @Test
    void wrongPasswordReturnsToLoginPage() throws Exception {
        mockMvc.perform(formLogin("/login").userParameter("email")
                        .user("login-wrong-password@example.com").password("wrong"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void homePageShowsEmailAndPermissions() throws Exception {
        mockMvc.perform(get("/").with(httpBasic("manager@example.com", "manager-password")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("manager@example.com")))
                .andExpect(content().string(containsString("VIEW_ADMIN, VIEW_INFO")))
                .andExpect(content().string(not(containsString("FACTOR_"))));
    }

    @Test
    void homePageLinksOnlyToPagesUserMayOpen() throws Exception {
        mockMvc.perform(get("/").with(httpBasic("reader@example.com", "reader-password")))
                .andExpect(content().string(containsString("href=\"/info\"")))
                .andExpect(content().string(not(containsString("href=\"/admin"))));
    }

    @Test
    void logoutPageAsksToConfirm() throws Exception {
        mockMvc.perform(get("/logout").with(httpBasic("reader@example.com", "reader-password")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/logout\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    void logoutReturnsToLoginPage() throws Exception {
        mockMvc.perform(logout("/logout"))
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());
    }
}
