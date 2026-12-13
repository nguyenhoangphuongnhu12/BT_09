package vn.iotstar.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import vn.iotstar.security.CustomUserDetails;

@Controller
public class HomeController {
    @GetMapping("/")
    public String root(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal == null) {
            return "redirect:/login";
        }
        return principal.isAdmin() ? "redirect:/admin/dashboard" : "redirect:/home";
    }

    @GetMapping("/403")
    public String forbidden() {
        return "errors/403";
    }
}
