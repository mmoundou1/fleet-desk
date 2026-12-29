package com.moundou.fleetdesk.identity;

import java.util.Locale;

/** The five roles (Auth.Roles-1). An employee may hold several. */
public enum Role {
    RENTAL_AGENT("Rental agent"),
    FLEET_MANAGER("Fleet manager"),
    BRANCH_MANAGER("Branch manager"),
    ACCOUNTANT("Accountant"),
    SYSTEM_ADMINISTRATOR("System administrator");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    /** The name shown on screen. */
    public String label() {
        return label;
    }

    /** The value stored in {@code employee_role.role}. */
    String stored() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Role fromStored(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }
}
