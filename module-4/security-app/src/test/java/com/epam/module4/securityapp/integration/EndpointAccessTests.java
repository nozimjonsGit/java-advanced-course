package com.epam.module4.securityapp.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epam.module4.securityapp.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Checks which users may call each endpoint, as the users from {@code application-test.yml}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class EndpointAccessTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void aboutIsPublic() throws Exception {
        mockMvc.perform(get("/about"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application").value("security-app"));
    }

    @Test
    void readinessIsPublicForContainerHealthCheck() throws Exception {
        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void readerSeesInfo() throws Exception {
        mockMvc.perform(get("/info").with(reader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application").value("MVC application"))
                .andExpect(jsonPath("$.uptimeSeconds").isNumber());
    }

    @Test
    void managerSeesInfo() throws Exception {
        mockMvc.perform(get("/info").with(manager())).andExpect(status().isOk());
    }

    @Test
    void adminCannotSeeInfo() throws Exception {
        mockMvc.perform(get("/info").with(admin())).andExpect(status().isForbidden());
    }

    @Test
    void userWithoutPermissionsCannotSeeInfo() throws Exception {
        mockMvc.perform(get("/info").with(nobody())).andExpect(status().isForbidden());
    }

    @Test
    void adminSeesAdminArea() throws Exception {
        mockMvc.perform(get("/admin").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user").value("admin@example.com"));
    }

    @Test
    void managerSeesAdminArea() throws Exception {
        mockMvc.perform(get("/admin").with(manager())).andExpect(status().isOk());
    }

    @Test
    void readerCannotSeeAdminArea() throws Exception {
        mockMvc.perform(get("/admin").with(reader())).andExpect(status().isForbidden());
    }

    @Test
    void adminSeesBlockedUsers() throws Exception {
        mockMvc.perform(get("/admin/blocked-users").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void readerCannotSeeBlockedUsers() throws Exception {
        mockMvc.perform(get("/admin/blocked-users").with(reader())).andExpect(status().isForbidden());
    }

    @Test
    void emailIgnoresCase() throws Exception {
        mockMvc.perform(get("/info").with(httpBasic("Reader@Example.COM", "reader-password")))
                .andExpect(status().isOk());
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        mockMvc.perform(get("/info").with(httpBasic("access-wrong-password@example.com", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void browserWithoutLoginIsSentToLoginPage() throws Exception {
        mockMvc.perform(get("/info").accept(MediaType.TEXT_HTML))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void apiClientWithoutLoginIsUnauthorized() throws Exception {
        mockMvc.perform(get("/info").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    private static RequestPostProcessor reader() {
        return httpBasic("reader@example.com", "reader-password");
    }

    private static RequestPostProcessor admin() {
        return httpBasic("admin@example.com", "admin-password");
    }

    private static RequestPostProcessor manager() {
        return httpBasic("manager@example.com", "manager-password");
    }

    private static RequestPostProcessor nobody() {
        return httpBasic("nobody@example.com", "nobody-password");
    }
}
