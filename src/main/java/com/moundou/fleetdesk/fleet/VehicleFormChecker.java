package com.moundou.fleetdesk.fleet;

import java.util.HashMap;
import java.util.Map;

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

        Map<String, String> errors  = new HashMap<>();

        if(form.fleetId().isBlank())
            errors.put("fleetId", "must not be blank");
        if(form.registrationNumber().isBlank())
            errors.put("registrationNumber", "must not be blank");
        if(form.make() == null)
            errors.put("make", "must not be null");
        if(form.model().isBlank())
            errors.put("model", "must not be blank");
        if(form.year().isBlank())
            errors.put("year", "must not be blank");
        if(form.category() == null)
            errors.put("category", "must not be blank");
        if(form.seats().isBlank())
            errors.put("seats", "must not be blank");
        if(form.dailyRate().isBlank())
            errors.put("dailyRate", "must not be blank");
        if(form.mileage().isBlank())
            errors.put("mileage", "must not be blank");
        if(form.fuelLevel().isBlank())
            errors.put("fuelLevel", "must not be blank");
        if(Integer.parseInt(form.year()) < 1980 || Integer.parseInt(form.year()) > 2099)
            errors.put("year", "must be between 1980 and 2099");
        if(Integer.parseInt(form.seats()) < 1)
            errors.put("seats", "must be at least 1");
        if(Dollars.parseCents(form.dailyRate()).getAsInt() < 0)
            errors.put("dailyRate", "must not be negative");
        if(Integer.parseInt(form.mileage()) < 0)
            errors.put("mileage", "must not be negative");
        if(Integer.parseInt(form.fuelLevel()) < 0 || Integer.parseInt(form.fuelLevel()) > 4)
            errors.put("fuelLevel", "must be between 0 and 4");
        if(!form.category().equals(Category.ECONOMY_CAR.name())
                                                        && !form.category().equals(Category.CARGO_VAN.name())
                                                        && !form.category().equals(Category.SUV.name())
                                                        && !form.category().equals(Category.PASSENGER_VAN.name())
                                                        && !form.category().equals(Category.PICKUP_TRUCK.name())
                                                        && !form.category().equals(Category.SEDAN.name()))
            errors.put("category", "must be either economy car, or cargo van, or suv, or passenger van, " +
                                                                                        "or pickup truck, or sedan");


        if(!errors.isEmpty())
            return new CheckedForm.Invalid(errors);

        return new CheckedForm.Valid(new NewVehicle(form.fleetId(),
                                            form.registrationNumber(),
                                            form.make(),
                                            form.model(),
                                            Integer.parseInt(form.year()),
                                            Category.valueOf(form.category()),
                                            Integer.parseInt(form.seats()),
                                            Dollars.parseCents(form.dailyRate()).getAsInt(),
                                            Integer.parseInt(form.mileage()),
                                            Integer.parseInt(form.fuelLevel())));

    }

}
