package com.moundou.fleetdesk.identity;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import java.io.Serial;
import java.util.List;
import java.util.UUID;

/**
 * Who is signed in, as kept in the session. Controllers receive it with
 * {@code @AuthenticationPrincipal}.
 *
 * It is a snapshot taken at sign-in. A service that checks a role must read it again from
 * the database, so that a change by an administrator takes effect at once (Auth.Roles-3).
 */
public class SignedInEmployee extends DefaultOidcUser {

    @Serial
    private static final long serialVersionUID = 1L;

    private final UUID employeeId;
    private final String displayName;
    private final List<Role> roles;

    public SignedInEmployee(Employee employee, OidcUser user) {
        super(employee.roles().stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role.name())).toList(),
                user.getIdToken(), user.getUserInfo());
        this.employeeId = employee.id();
        this.displayName = employee.displayName();
        this.roles = employee.roles().stream().sorted().toList();
    }

    public UUID employeeId() {
        return employeeId;
    }

    public String displayName() {
        return displayName;
    }

    public List<Role> roles() {
        return roles;
    }
}
