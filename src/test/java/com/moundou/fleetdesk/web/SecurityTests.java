package com.moundou.fleetdesk.web;

import com.moundou.fleetdesk.fleet.VehicleRegistration;
import com.moundou.fleetdesk.identity.Employee;
import com.moundou.fleetdesk.identity.EmployeeSignIn;
import com.moundou.fleetdesk.identity.Role;
import com.moundou.fleetdesk.identity.SignedInEmployee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Fast suite. The outer wall, with no database at all. */
@WebMvcTest
@Import(SecurityConfig.class)
class SecurityTests {

    @Autowired MockMvc mvc;
    @MockitoBean EmployeeSignIn employeeSignIn;
    @MockitoBean VehicleRegistration registration;

    @ParameterizedTest
    @ValueSource(strings = {"/", "/vehicles", "/anything/else"})
    void everyScreenNeedsSignIn(String path) throws Exception {                    // T-Login-1a
        mvc.perform(get(path).accept(MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void theHealthCheckNeedsNeitherSignInNorDatabase() throws Exception {
        mvc.perform(get("/healthz")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("up"));
    }

    @Test
    void theSignInPageExplainsARefusal() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/login").param("refused", "deactivated"))
                .andExpect(content().string(containsString("no longer active")));
        mvc.perform(get("/login").param("refused", "<script>"))
                .andExpect(content().string(containsString("Please try again")));
    }

    @Test
    void homeShowsWhoIsSignedIn() throws Exception {
        mvc.perform(get("/").with(oidcLogin().oidcUser(ama())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hello, Ama")))
                .andExpect(content().string(containsString("Fleet manager")));
    }

    @Test
    void signingOutNeedsTheFormsToken() throws Exception {
        mvc.perform(post("/logout").with(oidcLogin().oidcUser(ama()))).andExpect(status().isForbidden());
        mvc.perform(post("/logout").with(oidcLogin().oidcUser(ama())).with(csrf()))
                .andExpect(redirectedUrl("/login?signedOut"));
    }

    private static SignedInEmployee ama() {
        Employee ama = new Employee(UUID.randomUUID(), "ama@example.com", "Ama", "sub-ama", true,
                Set.of(Role.RENTAL_AGENT, Role.FLEET_MANAGER));
        OidcIdToken token = OidcIdToken.withTokenValue("token").subject("sub-ama").build();
        return new SignedInEmployee(ama, new DefaultOidcUser(List.of(), token));
    }
}
