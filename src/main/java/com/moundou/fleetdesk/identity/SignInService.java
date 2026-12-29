package com.moundou.fleetdesk.identity;

import com.moundou.fleetdesk.identity.SignInResult.Admitted;
import com.moundou.fleetdesk.identity.SignInResult.Reason;
import com.moundou.fleetdesk.identity.SignInResult.Refused;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

/**
 * Decides whether a person the identity provider has just identified may enter
 * (Auth.Login-3). Only employees an administrator has registered are admitted; signing in
 * never creates one.
 *
 * An administrator registers an email address. At the first sign-in the employee is tied to
 * the provider's stable id, and from then on that id is what identifies them. So a person
 * who later receives a former colleague's address does not inherit the account.
 */
@Service
class SignInService {

    private final Employees employees;

    SignInService(Employees employees) {
        this.employees = employees;
    }

    SignInResult signIn(String subject, String email, boolean emailVerified) {
        Optional<Employee> known = employees.findByProviderSubject(subject);
        if (known.isPresent()) {
            return admitIfActive(known.get());
        }

        // First sign-in: the address is the only link to the registration, so it must be proven.
        if (email == null || !emailVerified) {
            return new Refused(Reason.EMAIL_NOT_VERIFIED);
        }
        Optional<Employee> registered = employees.findByEmail(email.toLowerCase(Locale.ROOT));
        if (registered.isEmpty()) {
            return new Refused(Reason.NOT_REGISTERED);
        }
        Employee employee = registered.get();
        if (!employee.active()) {
            return new Refused(Reason.DEACTIVATED);
        }
        if (!employees.linkProviderSubject(employee.id(), subject)) {
            return new Refused(Reason.NOT_REGISTERED);   // the address belongs to someone else's account
        }
        return new Admitted(employee);
    }

    private static SignInResult admitIfActive(Employee employee) {
        return employee.active() ? new Admitted(employee) : new Refused(Reason.DEACTIVATED);
    }
}
