package vn.iotstar.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.iotstar.dto.ChangePasswordDTO;
import vn.iotstar.dto.ProfileDTO;
import vn.iotstar.security.CustomUserDetails;
import vn.iotstar.security.CustomUserDetailsService;
import vn.iotstar.service.UserService;

@Controller
@RequestMapping("/profile")
public class ProfileController {
    private final UserService userService;
    private final CustomUserDetailsService userDetailsService;

    public ProfileController(UserService userService, CustomUserDetailsService userDetailsService) {
        this.userService = userService;
        this.userDetailsService = userDetailsService;
    }

    @GetMapping
    public String profile(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        ProfileDTO profile = new ProfileDTO();
        profile.setFullName(principal.getFullName());
        profile.setEmail(principal.getEmail());
        model.addAttribute("profileForm", profile);
        model.addAttribute("passwordForm", new ChangePasswordDTO());
        return "profile/form";
    }

    @PostMapping
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileDTO form,
                                BindingResult result, @AuthenticationPrincipal CustomUserDetails principal, Model model,
                                HttpServletRequest request, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("passwordForm", new ChangePasswordDTO());
            return "profile/form";
        }
        try {
            userService.updateProfile(principal.getId(), form.getFullName(), form.getEmail());
            refreshAuthentication(principal, request);
            redirect.addFlashAttribute("message", "Thông tin cá nhân đã được cập nhật.");
            return "redirect:/profile";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("error", exception.getMessage());
            model.addAttribute("passwordForm", new ChangePasswordDTO());
            return "profile/form";
        }
    }

    @PostMapping("/password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") ChangePasswordDTO form,
                                 BindingResult result, @AuthenticationPrincipal CustomUserDetails principal, Model model,
                                 RedirectAttributes redirect) {
        ProfileDTO profile = new ProfileDTO();
        profile.setFullName(principal.getFullName());
        profile.setEmail(principal.getEmail());
        model.addAttribute("profileForm", profile);
        if (result.hasErrors()) {
            return "profile/form";
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            model.addAttribute("passwordError", "Mật khẩu xác nhận không khớp.");
            return "profile/form";
        }
        try {
            userService.changePassword(principal.getId(), form.getCurrentPassword(), form.getNewPassword());
            redirect.addFlashAttribute("message", "Mật khẩu đã được cập nhật.");
            return "redirect:/profile";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("passwordError", exception.getMessage());
            return "profile/form";
        }
    }

    private void refreshAuthentication(CustomUserDetails principal, HttpServletRequest request) {
        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        CustomUserDetails updated = (CustomUserDetails) userDetailsService.loadUserByUsername(principal.getUsername());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                updated, current.getCredentials(), updated.getAuthorities()));
        SecurityContextHolder.setContext(context);
        request.getSession(true).setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
    }
}
