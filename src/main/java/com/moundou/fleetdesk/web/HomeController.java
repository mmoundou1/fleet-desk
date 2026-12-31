package com.moundou.fleetdesk.web;

import com.moundou.fleetdesk.identity.Role;
import com.moundou.fleetdesk.identity.SignedInEmployee;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Where an employee lands after signing in. It becomes the branch dashboard (FT-10.1). */
@Controller
class HomeController {

    @GetMapping("/")
    String home(@AuthenticationPrincipal SignedInEmployee employee, Model model) {
        model.addAttribute("employee", employee);
        model.addAttribute("mayRegisterVehicles", employee.roles().contains(Role.FLEET_MANAGER));
        return "home";
    }
}
