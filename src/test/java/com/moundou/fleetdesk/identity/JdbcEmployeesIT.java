package com.moundou.fleetdesk.identity;

import com.moundou.fleetdesk.support.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Slow suite. Employee storage against real PostgreSQL. */
class JdbcEmployeesIT {

    private JdbcClient jdbc;
    private JdbcEmployees employees;

    @BeforeEach
    void start() {
        TestDatabase.migrateFromEmpty();
        jdbc = JdbcClient.create(TestDatabase.dataSource());
        employees = new JdbcEmployees(jdbc);
        // registerFirst needs a transaction for its lock, which ApplicationIT covers; here a row is enough.
        jdbc.sql("""
                INSERT INTO employee (employee_id, email, display_name)
                VALUES (gen_random_uuid(), 'ama@example.com', 'Ama')""").update();
        jdbc.sql("""
                INSERT INTO employee_role
                SELECT employee_id, unnest(array['rental_agent', 'accountant']) FROM employee""").update();
    }

    @Test
    void anEmployeeIsReadWithEveryRole() {                                          // Auth.Roles-1
        assertThat(employees.findByEmail("ama@example.com")).hasValueSatisfying(ama -> {
            assertThat(ama.active()).isTrue();
            assertThat(ama.roles()).isEqualTo(Set.of(Role.RENTAL_AGENT, Role.ACCOUNTANT));
        });
    }

    @Test
    void anEmployeeIsTiedToOneGoogleAccountOnly() {
        var id = employees.findByEmail("ama@example.com").orElseThrow().id();

        assertThat(employees.linkProviderSubject(id, "sub-ama")).isTrue();
        assertThat(employees.linkProviderSubject(id, "sub-other")).isFalse();
        assertThat(employees.findByProviderSubject("sub-ama")).isPresent();
        assertThat(employees.findByProviderSubject("sub-other")).isEmpty();
    }

    @Test
    void everyRoleInTheCodeIsAcceptedByTheDatabaseAndNoOther() {
        jdbc.sql("DELETE FROM employee_role").update();
        for (Role role : Role.values()) {
            jdbc.sql("INSERT INTO employee_role SELECT employee_id, :role FROM employee")
                    .param("role", role.stored()).update();
        }
        assertThat(employees.findByEmail("ama@example.com").orElseThrow().roles()).containsExactlyInAnyOrder(Role.values());
        assertThatThrownBy(() -> jdbc.sql("INSERT INTO employee_role SELECT employee_id, 'owner' FROM employee").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
