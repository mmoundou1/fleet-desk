package com.moundou.fleetdesk.fleet;

/**
 * Step 2: is every field of the registration form filled in and valid?
 * (Fleet.Profile-1, Fleet.Profile-4)
 *
 * <h2>Yours to write</h2>
 * Pure code: no database, no Spring. {@code VehicleFormCheckerTests} is the specification.
 *
 * <ul>
 *   <li>Every field is required. A field that is missing, or only spaces, is an error.</li>
 *   <li>Spaces around a value are trimmed. The fleet ID and registration number are also
 *       upper-cased, because "abc-1234" and "ABC-1234" are the same plate.</li>
 *   <li>Year: 1980 to 2099. Seats: 1 or more. Daily rate: more than zero, read with
 *       {@link Dollars#parseCents}. Mileage: 0 or more. Fuel level: 0 to 4.</li>
 *   <li>Category: one of {@link Category}'s names.</li>
 *   <li>Every error is reported at once, under the name of its field in {@link VehicleForm}.</li>
 * </ul>
 */
final class VehicleFormChecker {

    private VehicleFormChecker() { }

    static CheckedForm check(VehicleForm form) {
        throw new UnsupportedOperationException("Yours to write");
    }
}
