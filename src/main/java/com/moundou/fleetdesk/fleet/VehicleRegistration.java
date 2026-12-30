package com.moundou.fleetdesk.fleet;

import com.moundou.fleetdesk.identity.AuditLog;
import com.moundou.fleetdesk.identity.Permissions;
import com.moundou.fleetdesk.identity.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Registers a vehicle (UC-08, Fleet.Profile-1 and -2).
 *
 * <h2>Yours to write</h2>
 * {@code VehicleRegistrationIT} is the specification. The steps, as agreed:
 *
 * <ol>
 *   <li>Is this an active fleet manager? {@link Permissions#requireAny} logs and throws if not.</li>
 *   <li>Is the form valid? Ask {@link VehicleFormChecker}.</li>
 *   <li>Are the fleet ID and the plate free? Ask {@link VehicleRepository}.</li>
 *   <li>Save the vehicle and its audit entry ("vehicle_registered") together, or neither.</li>
 * </ol>
 *
 * Between steps 3 and 4, somebody else can take the same fleet ID.
 * {@link VehicleRepository#insertIfFree} tells you when that has happened: read what it returns.
 */
@Service
public class VehicleRegistration {

    private final Permissions permissions;
    private final VehicleRepository vehicles;
    private final AuditLog audit;

    VehicleRegistration(Permissions permissions, VehicleRepository vehicles, AuditLog audit) {
        this.permissions = permissions;
        this.vehicles = vehicles;
        this.audit = audit;
    }

    /** @param actor the employee who clicked Save */
    @Transactional
    public RegistrationOutcome register(UUID actor, VehicleForm form) {

        permissions.requireAny(actor, "register vehicle", Role.FLEET_MANAGER);
        CheckedForm result = VehicleFormChecker.check(form);

        switch(result) {

            case CheckedForm.Valid valid -> {

                Map<String, String> errors = new HashMap<>();
                UUID vehicleId = UUID.randomUUID();
                boolean insertIfFree = vehicles.insertIfFree(vehicleId, valid.vehicle());

                if (insertIfFree) {
                    audit.record(actor, "vehicle_registered", vehicleId);
                    return new RegistrationOutcome.Registered(vehicleId, valid.vehicle().fleetId());
                }
                else {

                    boolean fleetIdTaken = vehicles.fleetIdTaken(valid.vehicle().fleetId());

                    if (fleetIdTaken)
                        errors.put("fleetId", "fleet ID is already taken");

                    boolean registrationNumberTaken = vehicles.registrationNumberTaken(valid.vehicle().registrationNumber());

                    if (registrationNumberTaken)
                        errors.put("registrationNumber", "registration number is already taken");

                    return new RegistrationOutcome.Rejected(errors);

                }

            }
            case CheckedForm.Invalid invalid ->  {
                return new RegistrationOutcome.Rejected(invalid.errors());
            }

        }

    }

}
