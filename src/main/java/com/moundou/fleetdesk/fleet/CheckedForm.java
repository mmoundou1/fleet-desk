package com.moundou.fleetdesk.fleet;

import java.util.Map;

/** What {@link VehicleFormChecker} found. */
public sealed interface CheckedForm {

    record Valid(NewVehicle vehicle) implements CheckedForm { }

    /** @param errors field name to the message shown beside it, such as "seats" to "Enter a whole number" */
    record Invalid(Map<String, String> errors) implements CheckedForm { }
}
