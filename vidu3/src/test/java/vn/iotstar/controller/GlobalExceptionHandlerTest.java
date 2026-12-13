package vn.iotstar.controller;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {
    @Test
    void redirectsOversizedProductCreateUploadBackToItsForm() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/admin/products");
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        String view = handler.handleMultipartException(
                new MultipartException("Maximum upload size exceeded"),
                request, redirectAttributes, new ExtendedModelMap());

        assertEquals("redirect:/admin/products/new", view);
        assertEquals("Maximum upload size exceeded", redirectAttributes.getFlashAttributes().get("error"));
    }

    @Test
    void redirectsOversizedProductUpdateUploadBackToItsEditForm() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/admin/products/42");
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        String view = handler.handleMultipartException(
                new MultipartException("Maximum upload size exceeded"),
                request, redirectAttributes, new ExtendedModelMap());

        assertEquals("redirect:/admin/products/42/edit", view);
        assertEquals("Maximum upload size exceeded", redirectAttributes.getFlashAttributes().get("error"));
    }
}
