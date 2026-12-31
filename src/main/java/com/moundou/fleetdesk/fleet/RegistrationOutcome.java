package com.moundou.fleetdesk.fleet;

import java.util.Map;
import java.util.UUID;

/** What came of an attempt to register a vehicle. The controller turns it into a page. */
public sealed interface RegistrationOutcome {

    record Registered(UUID vehicleId, String fleetId) implements RegistrationOutcome { }

    /** @param errors field name to the message shown beside it */
    record Rejected(Map<String, String> errors) implements RegistrationOutcome { }
}
