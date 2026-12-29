package com.moundou.fleetdesk.identity;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
class JdbcEmployees implements Employees {

    private static final String SELECT = """
            SELECT e.employee_id, e.email, e.display_name, e.provider_subject, e.status,
                   array(SELECT r.role FROM employee_role r WHERE r.employee_id = e.employee_id) AS roles
            FROM employee e
            """;

    private final JdbcClient jdbc;

    JdbcEmployees(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Employee> findByProviderSubject(String subject) {
        return find("WHERE e.provider_subject = :value", subject);
    }

    @Override
    public Optional<Employee> findByEmail(String email) {
        return find("WHERE e.email = :value", email);
    }

    private Optional<Employee> find(String where, String value) {
        return jdbc.sql(SELECT + where)
                .param("value", value)
                .query((rs, row) -> new Employee(
                        rs.getObject("employee_id", UUID.class),
                        rs.getString("email"),
                        rs.getString("display_name"),
                        rs.getString("provider_subject"),
                        "active".equals(rs.getString("status")),
                        Arrays.stream((String[]) rs.getArray("roles").getArray())
                                .map(Role::fromStored)
                                .collect(Collectors.toSet())))
                .optional();
    }

    @Override
    public boolean linkProviderSubject(UUID employeeId, String subject) {
        return jdbc.sql("""
                        UPDATE employee SET provider_subject = :subject
                        WHERE employee_id = :id AND provider_subject IS NULL
                        """)
                .param("subject", subject)
                .param("id", employeeId)
                .update() == 1;
    }

    @Override
    @Transactional
    public boolean registerFirst(String email, String displayName, Set<Role> roles) {
        // Two instances starting together must not both find the table empty.
        jdbc.sql("LOCK TABLE employee IN EXCLUSIVE MODE").update();
        if (jdbc.sql("SELECT EXISTS (SELECT 1 FROM employee)").query(Boolean.class).single()) {
            return false;
        }
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO employee (employee_id, email, display_name) VALUES (:id, :email, :name)")
                .param("id", id)
                .param("email", email)
                .param("name", displayName)
                .update();
        for (Role role : roles) {
            jdbc.sql("INSERT INTO employee_role (employee_id, role) VALUES (:id, :role)")
                    .param("id", id)
                    .param("role", role.stored())
                    .update();
        }
        return true;
    }
}
