package com.moundou.fleetdesk.fleet;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/** All the SQL on the vehicle table. No rules here: the service decides. */
@Repository
class VehicleRepository {

    private final JdbcClient jdbc;

    VehicleRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** True if any vehicle has this fleet ID, retired ones included. */
    boolean fleetIdTaken(String fleetId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM vehicle WHERE fleet_number = :id)")
                .param("id", fleetId)
                .query(Boolean.class).single();
    }

    /** True if a vehicle that isn't retired has this registration number. */
    boolean registrationNumberTaken(String registrationNumber) {
        return jdbc.sql("""
                        SELECT EXISTS (SELECT 1 FROM vehicle
                                       WHERE registration_number = :number AND status <> 'retired')
                        """)
                .param("number", registrationNumber)
                .query(Boolean.class).single();
    }

    /**
     * Saves the vehicle, unless its fleet ID or registration number is taken at that very
     * moment. If someone else is saving the same one, this waits to see whether they succeed.
     *
     * @return false if it was taken, in which case nothing was saved
     */
    boolean insertIfFree(UUID vehicleId, NewVehicle vehicle) {
        return jdbc.sql("""
                        INSERT INTO vehicle (vehicle_id, branch_id, fleet_number, registration_number, make, model,
                                             model_year, category, seats, daily_rate_cents, mileage, fuel_quarters)
                        SELECT :id, branch_id, :fleetId, :registration, :make, :model,
                               :year, :category, :seats, :rate, :mileage, :fuel
                        FROM branch
                        ON CONFLICT DO NOTHING
                        """)
                .param("id", vehicleId)
                .param("fleetId", vehicle.fleetId())
                .param("registration", vehicle.registrationNumber())
                .param("make", vehicle.make())
                .param("model", vehicle.model())
                .param("year", vehicle.year())
                .param("category", vehicle.category().stored())
                .param("seats", vehicle.seats())
                .param("rate", vehicle.dailyRateCents())
                .param("mileage", vehicle.mileage())
                .param("fuel", vehicle.fuelQuarters())
                .update() == 1;
    }
}
