package com.moundou.fleetdesk.identity;

import com.moundou.fleetdesk.identity.SignInResult.Admitted;
import com.moundou.fleetdesk.identity.SignInResult.Reason;
import com.moundou.fleetdesk.identity.SignInResult.Refused;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Fast suite. Who may enter (Auth.Login-3). */
class SignInServiceTests {

    private final InMemoryEmployees employees = new InMemoryEmployees();
    private final SignInService service = new SignInService(employees);

    @Test
    void aRegisteredEmployeeIsAdmittedAndTiedToTheirGoogleAccount() {
        employees.add("ama@example.com", null, true);

        assertThat(service.signIn("sub-ama", "Ama@Example.com", true)).isInstanceOf(Admitted.class);
        assertThat(employees.findByProviderSubject("sub-ama")).isPresent();
    }

    @Test
    void anUnregisteredPersonIsRefusedAndNotRegistered() {                          // T-Login-3a
        assertThat(service.signIn("sub-x", "x@example.com", true)).isEqualTo(new Refused(Reason.NOT_REGISTERED));
        assertThat(employees.byEmail).isEmpty();
    }

    @Test
    void aDeactivatedEmployeeIsRefused() {                                          // T-Login-3a
        employees.add("ben@example.com", "sub-ben", false);
        employees.add("cy@example.com", null, false);

        assertThat(service.signIn("sub-ben", "ben@example.com", true)).isEqualTo(new Refused(Reason.DEACTIVATED));
        assertThat(service.signIn("sub-cy", "cy@example.com", true)).isEqualTo(new Refused(Reason.DEACTIVATED));
        assertThat(employees.findByProviderSubject("sub-cy")).isEmpty();
    }

    @Test
    void anUnverifiedAddressProvesNothing() {
        employees.add("ama@example.com", null, true);

        assertThat(service.signIn("sub-ama", "ama@example.com", false)).isEqualTo(new Refused(Reason.EMAIL_NOT_VERIFIED));
        assertThat(service.signIn("sub-ama", null, true)).isEqualTo(new Refused(Reason.EMAIL_NOT_VERIFIED));
    }

    @Test
    void anotherGoogleAccountWithTheSameAddressDoesNotInheritTheEmployee() {
        employees.add("ama@example.com", "sub-ama", true);

        assertThat(service.signIn("sub-other", "ama@example.com", true)).isEqualTo(new Refused(Reason.NOT_REGISTERED));
    }

    @Test
    void anEmployeeWhoseAddressChangedAtGoogleIsStillRecognised() {
        employees.add("ama@example.com", "sub-ama", true);

        assertThat(service.signIn("sub-ama", "ama.new@example.com", true)).isInstanceOf(Admitted.class);
    }

    private static final class InMemoryEmployees implements Employees {

        final Map<String, Employee> byEmail = new HashMap<>();

        void add(String email, String subject, boolean active) {
            byEmail.put(email, new Employee(UUID.randomUUID(), email, email, subject, active, Set.of(Role.RENTAL_AGENT)));
        }

        @Override
        public Optional<Employee> findByProviderSubject(String subject) {
            return byEmail.values().stream().filter(e -> subject.equals(e.providerSubject())).findFirst();
        }

        @Override
        public Optional<Employee> findByEmail(String email) {
            return Optional.ofNullable(byEmail.get(email));
        }

        @Override
        public boolean linkProviderSubject(UUID id, String subject) {
            Employee e = byEmail.values().stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
            if (e.providerSubject() != null) {
                return false;
            }
            byEmail.put(e.email(), new Employee(id, e.email(), e.displayName(), subject, e.active(), e.roles()));
            return true;
        }

        @Override
        public boolean registerFirst(String email, String displayName, Set<Role> roles) {
            throw new UnsupportedOperationException();
        }
    }
}
