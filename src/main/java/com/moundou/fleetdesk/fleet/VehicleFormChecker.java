package com.moundou.fleetdesk.fleet;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Step 2: is every field of the registration form filled in and valid?
 * (Fleet.Profile-1, Fleet.Profile-4)
 *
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

        Map<String, String> errors  = new HashMap<>();

        String fleetId = trimmed(form.fleetId());
        if (isBlank(fleetId))
            errors.put("fleetId", "must not be blank");
        else
            fleetId = fleetId.toUpperCase(Locale.ROOT);

        String registrationNumber = trimmed(form.registrationNumber());
        if (isBlank(registrationNumber))
            errors.put("registrationNumber", "must not be blank");
        else
            registrationNumber = registrationNumber.toUpperCase(Locale.ROOT);

        String make = trimmed(form.make());
        if (isBlank(make))
            errors.put("make", "must not be blank");

        String model = trimmed(form.model());
        if (isBlank(model))
            errors.put("model", "must not be blank");

        Optional<Category> category = parseCategory(form.category());
        if (category.isEmpty())
            errors.put("category", "must be either economy car, or cargo van, or suv, or passenger van, " +
                    "or pickup truck, or sedan");

        OptionalInt year = wholeNumber(form.year(), 1980, 2099);
        if (year.isEmpty())
            errors.put("year", "must be between 1980 and 2099");

        OptionalInt seats = wholeNumber(form.seats(), 1, Integer.MAX_VALUE);
        if (seats.isEmpty())
            errors.put("seats", "must be whole number, 1 or more");

        OptionalInt dailyRate = Dollars.parseCents(trimmed(form.dailyRate()));
        if (dailyRate.isEmpty() || dailyRate.getAsInt() <= 0)
            errors.put("dailyRate", "must be greater than zero");

        OptionalInt mileage = wholeNumber(form.mileage(), 0, Integer.MAX_VALUE);
        if (mileage.isEmpty())
            errors.put("mileage", "must not be negative");

        OptionalInt fuelLevel = wholeNumber(form.fuelLevel(), 0, 4);
        if (fuelLevel.isEmpty())
            errors.put("fuelLevel", "must be between 0 and 4");

        if (!errors.isEmpty())
            return new CheckedForm.Invalid(errors);

        return new CheckedForm.Valid(new NewVehicle(fleetId,
                registrationNumber,
                make,
                model,
                year.getAsInt(),
                category.get(),
                seats.getAsInt(),
                dailyRate.getAsInt(),
                mileage.getAsInt(),
                fuelLevel.getAsInt()));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String trimmed(String value) {
        return value == null ? null : value.trim();
    }

    /** The number typed, or empty if it isn't a whole number from min to max. */
    private static OptionalInt wholeNumber(String typed, int min, int max) {
        if (typed == null || typed.isBlank()) {
            return OptionalInt.empty();
        }
        try {
            int value = Integer.parseInt(typed.trim());
            if (value < min || value > max) {
                return OptionalInt.empty();
            }
            return OptionalInt.of(value);
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }

    }

    private static Optional<Category> parseCategory(String typed) {
        if (isBlank(typed)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Category.valueOf(typed.trim()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }


}
