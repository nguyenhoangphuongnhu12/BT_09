package vn.iotstar.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import vn.iotstar.dto.ProductDTO;
import vn.iotstar.security.CustomUserDetails;
import vn.iotstar.service.ProductService;

@Controller
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping({"/home", "/products"})
    public String list(@RequestParam(defaultValue = "") String keyword,
                       @RequestParam(defaultValue = "0") int page,
                       @AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("products", productService.search(keyword, null, PageRequest.of(
                Math.max(page, 0), 12, Sort.by("createdAt").descending())));
        model.addAttribute("keyword", keyword);
        model.addAttribute("customerName", principal.getFullName());
        model.addAttribute("storefrontView", true);
        return "products/list";
    }

    @GetMapping("/products/{id}")
    public String detail(@PathVariable Long id, Model model) {
        ProductDTO product = productService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        model.addAttribute("product", product);
        model.addAttribute("storefrontView", true);
        return "products/detail";
    }
}
