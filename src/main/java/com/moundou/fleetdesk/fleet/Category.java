package com.moundou.fleetdesk.fleet;

import java.util.Locale;

/** The six categories (Fleet.Profile-4). */
public enum Category {
    ECONOMY_CAR("Economy car"),
    SEDAN("Sedan"),
    SUV("SUV"),
    PICKUP_TRUCK("Pickup truck"),
    PASSENGER_VAN("Passenger van"),
    CARGO_VAN("Cargo van");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    /** The name shown on screen. */
    public String label() {
        return label;
    }

    /** The value stored in {@code vehicle.category}. */
    String stored() {
        return name().toLowerCase(Locale.ROOT);
    }
}
