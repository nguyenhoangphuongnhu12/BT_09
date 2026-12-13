package vn.iotstar.controller;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.iotstar.dto.ProductDTO;
import vn.iotstar.security.CustomUserDetails;
import vn.iotstar.service.ProductService;

@Controller
@RequestMapping("/admin/products")
public class AdminProductController {
    private static final Logger logger = LoggerFactory.getLogger(AdminProductController.class);

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String keyword,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("products", productService.search(keyword, null, PageRequest.of(
                Math.max(page, 0), 10, Sort.by("createdAt").descending())));
        model.addAttribute("keyword", keyword);
        return "admin/products";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new ProductDTO());
        model.addAttribute("formAction", "/admin/products");
        return "products/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") ProductDTO form, BindingResult result,
                         @AuthenticationPrincipal CustomUserDetails principal, Model model,
                         RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("formAction", "/admin/products");
            return "products/form";
        }
        try {
            productService.create(form, principal.getId());
            redirect.addFlashAttribute("message", "Đã tạo sản phẩm.");
            return "redirect:/admin/products";
        } catch (RuntimeException exception) {
            return renderSaveError(exception, "/admin/products", model);
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        ProductDTO form = productService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        model.addAttribute("form", form);
        model.addAttribute("formAction", "/admin/products/" + id);
        return "products/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") ProductDTO form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("formAction", "/admin/products/" + id);
            return "products/form";
        }
        try {
            productService.update(id, form, null, true);
            redirect.addFlashAttribute("message", "Đã cập nhật sản phẩm.");
            return "redirect:/admin/products";
        } catch (RuntimeException exception) {
            return renderSaveError(exception, "/admin/products/" + id, model);
        }
    }

    private String renderSaveError(RuntimeException exception, String formAction, Model model) {
        logger.error("Không thể lưu sản phẩm: {}", exception.getMessage(), exception);
        model.addAttribute("formAction", formAction);
        model.addAttribute("error", exception.getMessage() == null
                ? exception.getClass().getSimpleName()
                : exception.getMessage());
        return "products/form";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        productService.delete(id, null, true);
        redirect.addFlashAttribute("message", "Đã xóa sản phẩm.");
        return "redirect:/admin/products";
    }
}
