package com.moundou.fleetdesk.identity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

/**
 * Solves the first sign-in: only an administrator can register employees, and a new
 * database has none. If FIRST_ADMIN_EMAIL is set and no employee exists, that address is
 * registered as a system administrator. Once anyone is registered, the setting does nothing.
 */
@Component
class FirstAdministrator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstAdministrator.class);

    private final Employees employees;
    private final String email;

    FirstAdministrator(Employees employees, @Value("${fleetdesk.first-admin-email}") String email) {
        this.employees = employees;
        this.email = email.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!email.isEmpty()
                && employees.registerFirst(email, email, Set.of(Role.SYSTEM_ADMINISTRATOR))) {
            log.info("Registered the first system administrator from FIRST_ADMIN_EMAIL");
        }
    }
}
