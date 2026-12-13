package vn.iotstar.controller;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mail.MailSendException;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import vn.iotstar.dto.RegisterDTO;
import vn.iotstar.service.AuthService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthControllerTest {
    @Test
    void keepsRegistrationFormAndShowsMessageWhenOtpEmailFails() {
        AuthService authService = mock(AuthService.class);
        AuthController controller = new AuthController(authService);
        RegisterDTO form = new RegisterDTO();
        ExtendedModelMap model = new ExtendedModelMap();
        when(authService.register(form)).thenThrow(new MailSendException("SMTP unavailable"));

        String view = controller.register(
                form, new BeanPropertyBindingResult(form, "form"), model, new RedirectAttributesModelMap());

        assertEquals("auth/register", view);
        assertSame(form, model.getAttribute("form"));
        assertEquals("Không gửi được mã OTP qua email: SMTP unavailable", model.getAttribute("error"));
    }

    @Test
    void redirectsToOtpWhenConsoleFallbackKeepsRegistrationToken() {
        AuthService authService = mock(AuthService.class);
        AuthController controller = new AuthController(authService);
        RegisterDTO form = new RegisterDTO();
        form.setEmail("person@example.com");
        when(authService.register(form)).thenReturn(false);
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        String view = controller.register(
                form, new BeanPropertyBindingResult(form, "form"), new ExtendedModelMap(), redirect);

        assertEquals("redirect:/verify-otp", view);
        assertEquals("Không gửi được email SMTP; hãy dùng mã OTP được in trên Console của server.",
                redirect.getFlashAttributes().get("message"));
    }

    @Test
    void reportsDatabaseCauseSeparatelyFromSmtpFailures() {
        AuthService authService = mock(AuthService.class);
        AuthController controller = new AuthController(authService);
        RegisterDTO form = new RegisterDTO();
        ExtendedModelMap model = new ExtendedModelMap();
        when(authService.register(form)).thenThrow(
                new DataIntegrityViolationException("Could not save registration",
                        new IllegalStateException("username column conversion failed")));

        String view = controller.register(
                form, new BeanPropertyBindingResult(form, "form"), model, new RedirectAttributesModelMap());

        assertEquals("auth/register", view);
        assertEquals("Lỗi cơ sở dữ liệu khi đăng ký: username column conversion failed",
                model.getAttribute("error"));
    }
}
