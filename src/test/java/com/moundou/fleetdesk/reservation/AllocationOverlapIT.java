package com.moundou.fleetdesk.reservation;

import com.moundou.fleetdesk.support.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Slow suite. The promise the whole product rests on: a vehicle is never allocated twice for
 * the same moment (INT-1, ADR-003). Checked against the database directly, because it must
 * hold even if the application code is wrong.
 */
class AllocationOverlapIT {

    private static final String MON = "2027-03-08T10:00:00Z";
    private static final String TUE = "2027-03-09T10:00:00Z";
    private static final String WED = "2027-03-10T10:00:00Z";
    private static final String THU = "2027-03-11T10:00:00Z";

    private JdbcClient jdbc;
    private TransactionTemplate transaction;
    private UUID employee;
    private UUID customer;
    private UUID corolla;
    private UUID civic;

    @BeforeEach
    void start() {
        TestDatabase.migrateFromEmpty();
        jdbc = JdbcClient.create(TestDatabase.dataSource());
        transaction = new TransactionTemplate(new JdbcTransactionManager(TestDatabase.dataSource()));

        employee = UUID.randomUUID();
        customer = UUID.randomUUID();
        UUID branch = UUID.randomUUID();
        jdbc.sql("INSERT INTO employee (employee_id, email, display_name) VALUES (?, 'ama@example.com', 'Ama')")
                .param(employee).update();
        jdbc.sql("INSERT INTO branch VALUES (?, 'Pilot')").param(branch).update();
        jdbc.sql("""
                INSERT INTO customer (customer_id, full_name, telephone, email, license_number, license_expires_on)
                VALUES (?, 'Benjamin Smith', '555-0100', 'ben@example.com', 'S-100', '2030-01-01')""")
                .param(customer).update();
        corolla = vehicle(branch, "VEH-0042", "ABC-1234", "Corolla");
        civic = vehicle(branch, "VEH-0043", "ABC-1235", "Civic");
    }

    @Test
    void anOverlapIsRefused() {
        reserve(corolla, MON, WED);

        assertThatThrownBy(() -> reserve(corolla, TUE, THU))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("allocation_no_overlap");
        assertThat(count("reservation")).as("the refused reservation left nothing behind").isOne();
    }

    @Test
    void onePeriodMayStartWhenAnotherEnds() {
        reserve(corolla, MON, TUE);
        reserve(corolla, TUE, WED);

        assertThat(count("allocation")).isEqualTo(2);
    }

    @Test
    void anotherVehicleIsNotAffected() {
        reserve(corolla, MON, WED);
        reserve(civic, MON, WED);

        assertThat(count("allocation")).isEqualTo(2);
    }

    @Test
    void aReleasedPeriodCanBePromisedAgain() {                                     // Reservation.Close-3
        reserve(corolla, MON, WED);
        jdbc.sql("UPDATE allocation SET active = false").update();
        reserve(corolla, MON, WED);

        assertThat(count("allocation")).isEqualTo(2);
    }

    @Test
    void anExtensionCannotRunIntoTheNextReservation() {                            // Rental.Extend-2
        UUID first = reserve(corolla, MON, TUE);
        reserve(corolla, WED, THU);

        extend(first, MON, WED);
        assertThatThrownBy(() -> extend(first, MON, "2027-03-10T10:01:00Z"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void ofFiftySimultaneousReservationsExactlyOneIsSaved() throws Exception {     // T-Create-4a, at the database
        int agents = 50;
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> attempts = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(agents)) {
            for (int i = 0; i < agents; i++) {
                attempts.add(pool.submit(() -> {
                    go.await();
                    try {
                        reserve(corolla, MON, WED);
                        return true;
                    } catch (org.springframework.dao.DataAccessException refused) {
                        return false;
                    }
                }));
            }
            go.countDown();
        }

        int saved = 0;
        for (Future<Boolean> attempt : attempts) {
            saved += attempt.get() ? 1 : 0;
        }
        assertThat(saved).isOne();
        assertThat(count("reservation")).isOne();
        assertThat(count("allocation")).isOne();
    }

    private UUID vehicle(UUID branch, String fleetNumber, String registration, String model) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO vehicle (vehicle_id, branch_id, fleet_number, registration_number, make, model,
                                     model_year, category, seats, daily_rate_cents, mileage, fuel_quarters)
                VALUES (?, ?, ?, ?, 'Make', ?, 2024, 'economy_car', 5, 4500, 32450, 3)""")
                .params(id, branch, fleetNumber, registration, model).update();
        return id;
    }

    /** A reservation and its allocation, saved together or not at all. */
    private UUID reserve(UUID vehicle, String from, String to) {
        UUID id = UUID.randomUUID();
        transaction.executeWithoutResult(status -> {
            jdbc.sql("""
                    INSERT INTO reservation (reservation_id, confirmation_number, customer_id, vehicle_id,
                                             pickup_at, return_at, created_by, submission_key)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)""")
                    .params(id, id.toString(), customer, vehicle, OffsetDateTime.parse(from),
                            OffsetDateTime.parse(to), employee, UUID.randomUUID())
                    .update();
            jdbc.sql("""
                    INSERT INTO allocation (allocation_id, vehicle_id, reservation_id, period)
                    VALUES (?, ?, ?, tstzrange(?, ?))""")
                    .params(UUID.randomUUID(), vehicle, id, OffsetDateTime.parse(from), OffsetDateTime.parse(to))
                    .update();
        });
        return id;
    }

    private void extend(UUID reservation, String from, String to) {
        jdbc.sql("UPDATE allocation SET period = tstzrange(?, ?) WHERE reservation_id = ?")
                .params(OffsetDateTime.parse(from), OffsetDateTime.parse(to), reservation).update();
    }

    private int count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table).query(Integer.class).single();
    }
}
