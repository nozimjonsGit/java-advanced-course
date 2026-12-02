package com.epam.module4.secretprovider.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.epam.module4.secretprovider.TestcontainersConfiguration;
import com.epam.module4.secretprovider.entity.Permission;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class SecretPagesTests {

    private static final String LINK_PATTERN = "http://localhost/secrets/[A-Za-z0-9_-]{43}";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sendsVisitorToLoginPage() throws Exception {
        mockMvc.perform(get("/")).andExpect(redirectedUrl("/login"));
    }

    @Test
    void logsInWithEmailAndPassword() throws Exception {
        mockMvc.perform(formLogin("/login").userParameter("email")
                        .user("alice@example.com").password("alice-password"))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withUsername("alice@example.com"));
    }

    @Test
    void userWithoutStandardPermissionCannotCreateSecrets() throws Exception {
        mockMvc.perform(get("/").with(user("carol@example.com"))).andExpect(status().isForbidden());
    }

    @Test
    void userWithoutStandardPermissionCannotOpenSecrets() throws Exception {
        String link = createSecret("the password is swordfish");

        mockMvc.perform(get(link).with(user("carol@example.com"))).andExpect(status().isForbidden());
        mockMvc.perform(post(link).with(user("carol@example.com")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void userWithoutStandardPermissionCanLogOut() throws Exception {
        mockMvc.perform(get("/logout").with(user("carol@example.com"))).andExpect(status().isOk());
    }

    @Test
    void showsSecretForm() throws Exception {
        mockMvc.perform(get("/").with(sender()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"content\"")));
    }

    @Test
    void createsLinkToSecret() throws Exception {
        String link = createSecret("the password is swordfish");

        assertThat(link).matches(LINK_PATTERN);
    }

    @Test
    void showsLinkAfterCreatingSecret() throws Exception {
        String link = createSecret("the password is swordfish");

        mockMvc.perform(get("/secrets/created").with(sender()).flashAttr("link", link))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(link)));
    }

    @Test
    void createdPageWithoutNewSecretGoesToForm() throws Exception {
        mockMvc.perform(get("/secrets/created").with(sender())).andExpect(redirectedUrl("/"));
    }

    @Test
    void rejectsBlankSecret() throws Exception {
        mockMvc.perform(post("/secrets").with(sender()).with(csrf()).param("content", "  "))
                .andExpect(status().isOk())
                .andExpect(view().name("secret-form"))
                .andExpect(content().string(containsString("Enter a secret")));
    }

    @Test
    void rejectsSecretLongerThan10000Characters() throws Exception {
        mockMvc.perform(post("/secrets").with(sender()).with(csrf()).param("content", "a".repeat(10_001)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("The secret can have at most 10000 characters")));
    }

    @Test
    void recipientConfirmsBeforeSeeingSecret() throws Exception {
        String link = createSecret("the password is swordfish");

        mockMvc.perform(get(link).with(recipient()))
                .andExpect(status().isOk())
                .andExpect(view().name("secret-confirm"))
                .andExpect(content().string(not(containsString("swordfish"))));
    }

    @Test
    void recipientOpensSecretOnce() throws Exception {
        String link = createSecret("the password is <b>swordfish</b>");

        mockMvc.perform(post(link).with(recipient()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("the password is &lt;b&gt;swordfish&lt;/b&gt;")));

        mockMvc.perform(get(link).with(recipient()))
                .andExpect(status().isNotFound())
                .andExpect(view().name("secret-not-found"));
        mockMvc.perform(post(link).with(recipient()).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(view().name("secret-not-found"));
    }

    @Test
    void unknownLinkOpensNoSecret() throws Exception {
        mockMvc.perform(get("/secrets/unknown").with(recipient()))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("This link opens no secret")));
    }

    private String createSecret(String content) throws Exception {
        return (String) mockMvc.perform(post("/secrets").with(sender()).with(csrf()).param("content", content))
                .andExpect(redirectedUrl("/secrets/created"))
                .andExpect(flash().attributeExists("link"))
                .andReturn()
                .getFlashMap()
                .get("link");
    }

    private static RequestPostProcessor sender() {
        return user("alice@example.com").authorities(() -> Permission.STANDARD.name());
    }

    private static RequestPostProcessor recipient() {
        return user("bob@example.com").authorities(() -> Permission.STANDARD.name());
    }
}
