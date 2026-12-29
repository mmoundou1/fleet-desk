package com.moundou.fleetdesk.fleet;

import java.math.BigDecimal;
import java.util.OptionalInt;

/** Turns a typed amount into whole cents (CON-3). */
final class Dollars {

    private Dollars() { }

    /** "45" and "45.00" give 4500. Anything else that isn't dollars and cents gives nothing. */
    static OptionalInt parseCents(String typed) {
        if (typed == null || !typed.strip().matches("\\d{1,6}(\\.\\d{1,2})?")) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(new BigDecimal(typed.strip()).movePointRight(2).intValueExact());
    }
}
