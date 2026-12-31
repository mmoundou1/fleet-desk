package com.moundou.fleetdesk.fleet;

import com.moundou.fleetdesk.NotPermittedException;
import com.moundou.fleetdesk.fleet.RegistrationOutcome.Registered;
import com.moundou.fleetdesk.fleet.RegistrationOutcome.Rejected;
import com.moundou.fleetdesk.identity.AuditLog;
import com.moundou.fleetdesk.support.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static com.moundou.fleetdesk.fleet.VehicleFormCheckerTests.formWith;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

/** Slow suite. Registering a vehicle, steps 1 to 4, against real PostgreSQL. */
@SpringBootTest
class VehicleRegistrationIT {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        TestDatabase.wipe();
        TestDatabase.register(registry);
    }

    @Autowired VehicleRegistration registration;
    @Autowired JdbcClient jdbc;
    @Autowired PlatformTransactionManager transactions;
    @MockitoSpyBean AuditLog audit;

    private UUID fleetManager;

    @BeforeEach
    void start() {
        jdbc.sql("TRUNCATE employee, vehicle CASCADE").update();
        fleetManager = employee("fleet_manager");
    }

    @Test
    void aFleetManagerRegistersAVehicle() {                                        // T-Vehicle-1a
        RegistrationOutcome outcome = registration.register(fleetManager, formWith(Map.of()));

        assertThat(outcome).isInstanceOfSatisfying(Registered.class, registered -> {
            assertThat(registered.fleetId()).isEqualTo("VEH-0061");
            assertThat(jdbc.sql("SELECT status || ' ' || daily_rate_cents FROM vehicle WHERE vehicle_id = ?")
                    .param(registered.vehicleId()).query(String.class).single()).isEqualTo("in_service 4500");
            assertThat(jdbc.sql("SELECT employee_id FROM audit_entry WHERE action = 'vehicle_registered' AND record_id = ?")
                    .param(registered.vehicleId()).query(UUID.class).single()).isEqualTo(fleetManager);
        });
    }

    @Test
    void anyoneElseIsRefusedBeforeTheFormIsEvenRead() {                            // case C, Auth.Roles-2
        UUID agent = employee("rental_agent");

        assertThatThrownBy(() -> registration.register(agent, formWith(Map.of())))
                .isInstanceOf(NotPermittedException.class);
        assertThatThrownBy(() -> registration.register(agent, formWith(Map.of("seats", "none"))))
                .as("a form with mistakes gets the same answer").isInstanceOf(NotPermittedException.class);
        assertThat(count("vehicle")).isZero();
    }

    @Test
    void aDeactivatedFleetManagerIsRefused() {
        jdbc.sql("UPDATE employee SET status = 'deactivated'").update();

        assertThatThrownBy(() -> registration.register(fleetManager, formWith(Map.of())))
                .isInstanceOf(NotPermittedException.class);
    }

    @Test
    void aFormWithMistakesSavesNothing() {
        assertThat(errorsOf(registration.register(fleetManager, formWith(Map.of("seats", "0"))))).containsOnlyKeys("seats");
        assertThat(count("vehicle")).isZero();
        assertThat(count("audit_entry")).isZero();
    }

    @Test
    void aFleetIdIsNeverReusedEvenAfterRetirement() {                              // case A, T-Vehicle-2a
        registration.register(fleetManager, formWith(Map.of()));
        jdbc.sql("UPDATE vehicle SET status = 'retired'").update();

        assertThat(errorsOf(registration.register(fleetManager, formWith(Map.of("registrationNumber", "XYZ-9999")))))
                .containsOnlyKeys("fleetId");
    }

    @Test
    void aPlateCanBeReusedOnlyOnceItsVehicleIsRetired() {                          // case B, T-Vehicle-2b
        registration.register(fleetManager, formWith(Map.of()));
        VehicleForm samePlate = formWith(Map.of("fleetId", "VEH-0062"));

        assertThat(errorsOf(registration.register(fleetManager, samePlate))).containsOnlyKeys("registrationNumber");
        jdbc.sql("UPDATE vehicle SET status = 'retired'").update();
        assertThat(registration.register(fleetManager, samePlate)).isInstanceOf(Registered.class);
    }

    @Test
    void whenBothAreTakenBothAreReported() {
        registration.register(fleetManager, formWith(Map.of()));

        assertThat(errorsOf(registration.register(fleetManager, formWith(Map.of()))))
                .containsOnlyKeys("fleetId", "registrationNumber");
    }

    /**
     * Case D, made to happen every time. Another manager has saved VEH-0061 but their
     * transaction hasn't ended, so our check can't see it and says "free". Our save then
     * waits for theirs. When theirs is committed, ours must answer politely.
     */
    @Test
    void theManagerWhoSavesSecondIsToldTheFleetIdIsTaken() throws Exception {      // case D
        CompletableFuture<RegistrationOutcome> second = new TransactionTemplate(transactions).execute(tx -> {
            jdbc.sql("""
                    INSERT INTO vehicle SELECT gen_random_uuid(), branch_id, 'VEH-0061', 'OTHER-1', 'Honda', 'Civic',
                                               2024, 'sedan', 5, 4800, 10, 4 FROM branch""").update();
            CompletableFuture<RegistrationOutcome> attempt =
                    CompletableFuture.supplyAsync(() -> registration.register(fleetManager, formWith(Map.of())));
            waitUntilSomeoneIsBlocked(attempt);
            return attempt;
        });

        assertThat(errorsOf(second.get(10, TimeUnit.SECONDS))).containsOnlyKeys("fleetId");
        assertThat(count("vehicle")).isOne();
        assertThat(count("audit_entry")).as("nothing is recorded for a save that didn't happen").isZero();
    }

    @Test
    void theVehicleAndItsAuditEntryAreSavedTogetherOrNotAtAll() {                  // INT-3
        doThrow(new IllegalStateException("disk full")).when(audit).record(any(), any(), any());

        assertThatThrownBy(() -> registration.register(fleetManager, formWith(Map.of())))
                .hasMessage("disk full");
        assertThat(count("vehicle")).isZero();
    }

    /** Returns once another connection is waiting for a lock, or the attempt has already ended. */
    private void waitUntilSomeoneIsBlocked(CompletableFuture<?> attempt) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (!attempt.isDone() && System.nanoTime() < deadline) {
            if (jdbc.sql("""
                    SELECT EXISTS (SELECT 1 FROM pg_stat_activity
                                   WHERE datname = current_database() AND wait_event_type = 'Lock')""")
                    .query(Boolean.class).single()) {
                return;
            }
            Thread.onSpinWait();
        }
    }

    private UUID employee(String role) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO employee (employee_id, email, display_name) VALUES (?, ?, ?)")
                .params(id, role + "@example.com", role).update();
        jdbc.sql("INSERT INTO employee_role VALUES (?, ?)").params(id, role).update();
        return id;
    }

    private int count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table).query(Integer.class).single();
    }

    private static Map<String, String> errorsOf(RegistrationOutcome outcome) {
        assertThat(outcome).isInstanceOf(Rejected.class);
        return ((Rejected) outcome).errors();
    }
}
