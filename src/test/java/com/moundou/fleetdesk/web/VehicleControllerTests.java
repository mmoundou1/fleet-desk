package com.moundou.fleetdesk.web;

import com.moundou.fleetdesk.NotPermittedException;
import com.moundou.fleetdesk.fleet.RegistrationOutcome.Registered;
import com.moundou.fleetdesk.fleet.RegistrationOutcome.Rejected;
import com.moundou.fleetdesk.fleet.VehicleForm;
import com.moundou.fleetdesk.fleet.VehicleRegistration;
import com.moundou.fleetdesk.identity.Employee;
import com.moundou.fleetdesk.identity.EmployeeSignIn;
import com.moundou.fleetdesk.identity.Role;
import com.moundou.fleetdesk.identity.SignedInEmployee;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Fast suite. The registration screen, with a stand-in for the service. */
@WebMvcTest(VehicleController.class)
@Import(SecurityConfig.class)
class VehicleControllerTests {

    private static final UUID ACTOR = UUID.randomUUID();

    @Autowired MockMvc mvc;
    @MockitoBean VehicleRegistration registration;
    @MockitoBean EmployeeSignIn employeeSignIn;

    @Test
    void aFleetManagerSeesAnEmptyForm() throws Exception {
        mvc.perform(get("/vehicles/new").with(signedInAs(Role.FLEET_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"fleetId\"")))
                .andExpect(content().string(containsString("Pickup truck")))
                .andExpect(content().string(not(containsString("class=\"error\""))));
    }

    @Test
    void anyoneElseDoesNotSeeTheForm() throws Exception {
        mvc.perform(get("/vehicles/new").with(signedInAs(Role.RENTAL_AGENT))).andExpect(status().isForbidden());
    }

    @Test
    void theServiceReceivesWhoIsSignedInAndWhatWasTyped() throws Exception {
        when(registration.register(any(), any())).thenReturn(new Registered(UUID.randomUUID(), "VEH-0061"));

        mvc.perform(aCorrectForm().with(signedInAs(Role.FLEET_MANAGER)));

        verify(registration).register(ACTOR, new VehicleForm(
                "veh-0061", "ABC-1234", "Toyota", "Corolla", "2024", "SUV", "5", "45.50", "32450", "3"));
    }

    @Test
    void afterRegisteringTheBrowserIsRedirectedWithAMessage() throws Exception {
        when(registration.register(any(), any())).thenReturn(new Registered(UUID.randomUUID(), "VEH-0061"));

        mvc.perform(aCorrectForm().with(signedInAs(Role.FLEET_MANAGER)))
                .andExpect(redirectedUrl("/vehicles/new"))
                .andExpect(flash().attribute("message", containsString("VEH-0061")));
    }

    @Test
    void afterAMistakeTheFormKeepsWhatWasTypedAndShowsTheErrors() throws Exception {      // UI-1
        when(registration.register(any(), any())).thenReturn(new Rejected(Map.of("fleetId", "is already taken")));

        mvc.perform(aCorrectForm().with(signedInAs(Role.FLEET_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fleet ID is already taken")))
                .andExpect(content().string(containsString("value=\"Corolla\"")))
                .andExpect(content().string(containsString("value=\"SUV\" selected=\"selected\"")))
                .andExpect(content().string(containsString("Pickup truck")));
    }

    @Test
    void aRefusalByTheServiceIsA403() throws Exception {                                   // case C
        when(registration.register(any(), any())).thenThrow(new NotPermittedException("register a vehicle"));

        mvc.perform(aCorrectForm().with(signedInAs(Role.RENTAL_AGENT))).andExpect(status().isForbidden());
        verify(registration).register(any(), any());   // the service refused, not a missing page
    }

    private static MockHttpServletRequestBuilder aCorrectForm() {
        return post("/vehicles").with(csrf())
                .param("fleetId", "veh-0061").param("registrationNumber", "ABC-1234")
                .param("make", "Toyota").param("model", "Corolla").param("year", "2024")
                .param("category", "SUV").param("seats", "5").param("dailyRate", "45.50")
                .param("mileage", "32450").param("fuelLevel", "3");
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor signedInAs(Role role) {
        Employee ama = new Employee(ACTOR, "ama@example.com", "Ama", "sub-ama", true, Set.of(role));
        OidcIdToken token = OidcIdToken.withTokenValue("token").subject("sub-ama").build();
        return oidcLogin().oidcUser(new SignedInEmployee(ama, new DefaultOidcUser(List.of(), token)));
    }
}
