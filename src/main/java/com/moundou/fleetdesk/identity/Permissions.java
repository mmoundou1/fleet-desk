package com.moundou.fleetdesk.identity;

import com.moundou.fleetdesk.NotPermittedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * The permission check every service makes first (Auth.Roles-2, CON-1). It reads the roles
 * from the database, not from the session, so a change by an administrator counts at once.
 */
@Component
public class Permissions {

    private static final Logger log = LoggerFactory.getLogger(Permissions.class);

    private final JdbcClient jdbc;

    Permissions(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Returns quietly if the employee is active and holds at least one of the roles.
     * Otherwise logs the attempt (SEC-2) and throws. At least one role must be named: with
     * none, the call would mean nothing, so it doesn't compile.
     *
     * @param action what they are trying to do, for the log: "register a vehicle"
     */
    public void requireAny(UUID employeeId, String action, Role first, Role... others) {
        List<String> roles = Stream.concat(Stream.of(first), Stream.of(others)).map(Role::stored).toList();
        boolean permitted = jdbc.sql("""
                        SELECT EXISTS (SELECT 1 FROM employee JOIN employee_role USING (employee_id)
                                       WHERE employee_id = :id AND status = 'active' AND role IN (:roles))
                        """)
                .param("id", employeeId)
                .param("roles", roles)
                .query(Boolean.class).single();
        if (!permitted) {
            log.warn("Refused: employee {} tried to {}", employeeId, action);
            throw new NotPermittedException(action);
        }
    }
}
