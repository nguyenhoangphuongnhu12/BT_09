package vn.iotstar.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.iotstar.dto.UserDTO;
import vn.iotstar.service.UserService;

@Controller
@RequestMapping("/admin/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String keyword,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("users", userService.search(keyword, PageRequest.of(
                Math.max(page, 0), 10, Sort.by("id").descending())));
        model.addAttribute("keyword", keyword);
        return "users/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new UserDTO());
        model.addAttribute("formAction", "/admin/users");
        return "users/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") UserDTO form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("formAction", "/admin/users");
            return "users/form";
        }
        try {
            userService.create(form);
            redirect.addFlashAttribute("message", "Đã tạo người dùng.");
            return "redirect:/admin/users";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("formAction", "/admin/users");
            model.addAttribute("error", exception.getMessage());
            return "users/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        UserDTO form = userService.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));
        model.addAttribute("form", form);
        model.addAttribute("formAction", "/admin/users/" + id);
        return "users/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") UserDTO form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("formAction", "/admin/users/" + id);
            return "users/form";
        }
        try {
            userService.update(id, form);
            redirect.addFlashAttribute("message", "Đã cập nhật người dùng.");
            return "redirect:/admin/users";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("formAction", "/admin/users/" + id);
            model.addAttribute("error", exception.getMessage());
            return "users/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            userService.delete(id);
            redirect.addFlashAttribute("message", "Đã xóa người dùng.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/toggle-enabled")
    public String toggleEnabled(@PathVariable Long id, RedirectAttributes redirect) {
        userService.toggleEnabled(id);
        redirect.addFlashAttribute("message", "Đã cập nhật trạng thái tài khoản.");
        return "redirect:/admin/users";
    }
}
