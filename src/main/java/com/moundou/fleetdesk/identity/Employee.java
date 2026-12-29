package com.moundou.fleetdesk.identity;

import java.util.Set;
import java.util.UUID;

/**
 * An employee registered by a system administrator.
 *
 * @param providerSubject the identity provider's stable id for this person, or null until
 *                        they first sign in
 */
public record Employee(UUID id, String email, String displayName, String providerSubject,
                       boolean active, Set<Role> roles) {

    public Employee {
        roles = Set.copyOf(roles);
    }
}
