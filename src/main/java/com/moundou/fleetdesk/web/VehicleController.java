package com.moundou.fleetdesk.web;

import com.moundou.fleetdesk.fleet.VehicleRegistration;
import org.springframework.stereotype.Controller;

/**
 * The screen for registering a vehicle (UC-08).
 *
 * <h2>Yours to write</h2>
 * {@code VehicleControllerTests} is the specification, and the comment at the top of
 * {@code vehicle-new.html} lists what the page needs from you.
 *
 * <ul>
 *   <li>{@code GET /vehicles/new} shows an empty form, to fleet managers only.</li>
 *   <li>{@code POST /vehicles} hands the form to {@link VehicleRegistration}, then:
 *     <ul>
 *       <li>Registered: back to {@code /vehicles/new}, with a message naming the fleet ID.</li>
 *       <li>Rejected: the form again, with the errors and everything that was typed.</li>
 *     </ul></li>
 * </ul>
 */
@Controller
class VehicleController {

    private final VehicleRegistration registration;

    VehicleController(VehicleRegistration registration) {
        this.registration = registration;
    }
}
