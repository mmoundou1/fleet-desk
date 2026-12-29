package com.moundou.fleetdesk.identity;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Records who did what (Audit.Trail-1). Call it in the same transaction as the change itself. */
@Component
public class AuditLog {

    private final JdbcClient jdbc;

    AuditLog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** @param action in the past tense, such as "vehicle_registered" */
    public void record(UUID employeeId, String action, UUID recordId) {
        jdbc.sql("""
                        INSERT INTO audit_entry (audit_entry_id, employee_id, action, record_id)
                        VALUES (:id, :employee, :action, :record)
                        """)
                .param("id", UUID.randomUUID())
                .param("employee", employeeId)
                .param("action", action)
                .param("record", recordId)
                .update();
    }
}
