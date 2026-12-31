package com.moundou.fleetdesk.web;

import com.moundou.fleetdesk.NotPermittedException;
import com.moundou.fleetdesk.fleet.Category;
import com.moundou.fleetdesk.fleet.RegistrationOutcome;
import com.moundou.fleetdesk.fleet.VehicleForm;
import com.moundou.fleetdesk.fleet.VehicleRegistration;
import com.moundou.fleetdesk.identity.Role;
import com.moundou.fleetdesk.identity.SignedInEmployee;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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

    @GetMapping("/vehicles/new")
    String page(@AuthenticationPrincipal SignedInEmployee me, Model model) {
        if (!me.roles().contains(Role.FLEET_MANAGER)) {
            throw new NotPermittedException("register a vehicle");
        }

        return form(model, VehicleForm.empty());
    }

    @PostMapping("/vehicles")
    String save(@AuthenticationPrincipal SignedInEmployee me, VehicleForm vehicleForm,
                RedirectAttributes redirect, Model model) {
        return switch (registration.register(me.employeeId(), vehicleForm)) {
            case RegistrationOutcome.Registered registered -> {
                redirect.addFlashAttribute("message", registered.fleetId() + " is registered.");
                yield "redirect:/vehicles/new";
            }
            case RegistrationOutcome.Rejected rejected -> {
                model.addAttribute("errors", rejected.errors());
                yield form(model, vehicleForm);
            }
        };
    }

    private String form(Model model, VehicleForm vehicleForm) {
        model.addAttribute("form", vehicleForm);
        model.addAttribute("categories", Category.values());
        return "vehicle-new";
    }

}
