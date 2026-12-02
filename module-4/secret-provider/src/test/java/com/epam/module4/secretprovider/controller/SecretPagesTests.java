package com.epam.module4.secretprovider.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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
import org.springframework.mock.web.MockHttpSession;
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
    void readinessIsPublicForContainerHealthCheck() throws Exception {
        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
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
        MockHttpSession carol = logIn("carol@example.com", "carol-password");

        mockMvc.perform(get("/").session(carol)).andExpect(status().isForbidden());
        mockMvc.perform(post("/secrets").session(carol).with(csrf()).param("content", "secret"))
                .andExpect(status().isForbidden());
    }

    @Test
    void userWithoutStandardPermissionCannotOpenSecrets() throws Exception {
        String link = createSecret("the password is swordfish");
        MockHttpSession carol = logIn("carol@example.com", "carol-password");

        mockMvc.perform(get(link).session(carol)).andExpect(status().isForbidden());
        mockMvc.perform(post(link).session(carol).with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void userWithoutStandardPermissionCanLogOut() throws Exception {
        MockHttpSession carol = logIn("carol@example.com", "carol-password");

        mockMvc.perform(get("/logout").session(carol)).andExpect(status().isOk());
        mockMvc.perform(post("/logout").session(carol).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());
    }

    @Test
    void logOutEndsSession() throws Exception {
        MockHttpSession alice = logIn("alice@example.com", "alice-password");
        mockMvc.perform(get("/").session(alice)).andExpect(status().isOk());

        mockMvc.perform(post("/logout").session(alice).with(csrf())).andExpect(redirectedUrl("/login?logout"));

        mockMvc.perform(get("/").session(alice)).andExpect(redirectedUrl("/login"));
    }

    @Test
    void pagesSendNoReferrer() throws Exception {
        String link = createSecret("the password is swordfish");

        mockMvc.perform(get(link).with(recipient()))
                .andExpect(header().string("Referrer-Policy", "no-referrer"));
    }

    @Test
    void secretFormDoesNotLinkToItself() throws Exception {
        mockMvc.perform(get("/").with(sender()))
                .andExpect(content().string(not(containsString("New secret"))));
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

    private MockHttpSession logIn(String email, String password) throws Exception {
        return (MockHttpSession) mockMvc
                .perform(formLogin("/login").userParameter("email").user(email).password(password))
                .andExpect(authenticated().withUsername(email))
                .andReturn()
                .getRequest()
                .getSession(false);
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
