package com.moundou.fleetdesk.fleet;

/** A vehicle whose fields have all been checked, ready to save. Compare {@link VehicleForm}. */
public record NewVehicle(String fleetId, String registrationNumber, String make, String model, int year,
                         Category category, int seats, int dailyRateCents, int mileage, int fuelQuarters) {
}
