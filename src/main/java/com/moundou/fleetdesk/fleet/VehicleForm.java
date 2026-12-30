package com.moundou.fleetdesk.fleet;

/**
 * The registration form exactly as it was typed. Everything is text, because people type
 * anything, and because the form must show it again when there is an error (UI-1). Any field
 * can be null when a request is made by hand.
 *
 * @param category  the name of a {@link Category}, such as "SEDAN"
 * @param dailyRate in dollars, such as "45" or "45.50"
 * @param fuelLevel quarters of a tank, "0" to "4"
 */
public record VehicleForm(String fleetId, String registrationNumber, String make, String model, String year,
                          String category, String seats, String dailyRate, String mileage, String fuelLevel) {

    /** The form before anything has been typed. */
    public static VehicleForm empty() {
        return new VehicleForm(null, null, null, null, null, null, null, null, null, null);
    }
}
