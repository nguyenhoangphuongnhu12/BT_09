package vn.iotstar.controller;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import vn.iotstar.dto.ProductDTO;
import vn.iotstar.service.ProductService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminProductControllerTest {
    @Test
    void showsProductServiceErrorOnCreateForm() {
        ProductService productService = mock(ProductService.class);
        AdminProductController controller = new AdminProductController(productService);
        ProductDTO form = new ProductDTO();
        BindingResult bindingResult = mock(BindingResult.class);
        ExtendedModelMap model = new ExtendedModelMap();
        when(bindingResult.hasErrors()).thenReturn(false);
        when(productService.create(form, 17L)).thenThrow(new IllegalStateException("Cloudinary rejected the upload"));
        vn.iotstar.security.CustomUserDetails principal = mock(vn.iotstar.security.CustomUserDetails.class);
        when(principal.getId()).thenReturn(17L);

        String view = controller.create(form, bindingResult, principal, model, new RedirectAttributesModelMap());

        assertEquals("products/form", view);
        assertEquals("Cloudinary rejected the upload", model.getAttribute("error"));
        assertEquals("/admin/products", model.getAttribute("formAction"));
    }
}
