package com.moundou.fleetdesk.identity;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Data access for employees. An interface, so the sign-in rules can be tested without a database. */
interface Employees {

    Optional<Employee> findByProviderSubject(String subject);

    /** @param email in lower case */
    Optional<Employee> findByEmail(String email);

    /**
     * Ties an employee to their identity at the provider, on their first sign-in.
     *
     * @return false if the employee was already tied to one, in which case nothing changes
     */
    boolean linkProviderSubject(UUID employeeId, String subject);

    /**
     * Registers an employee, but only while there are none at all.
     *
     * @return false if any employee exists, in which case nothing changes
     */
    boolean registerFirst(String email, String displayName, Set<Role> roles);
}
