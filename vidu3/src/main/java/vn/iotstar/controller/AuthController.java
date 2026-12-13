package vn.iotstar.controller;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.iotstar.dto.ForgotPasswordDTO;
import vn.iotstar.dto.RegisterDTO;
import vn.iotstar.dto.ResetPasswordDTO;
import vn.iotstar.dto.VerifyOtpDTO;
import vn.iotstar.service.AuthService;

@Controller
public class AuthController {
    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("form", new RegisterDTO());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid RegisterDTO form, BindingResult result, Model model,
                           RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("form", form);
            return "auth/register";
        }
        try {
            boolean emailSent = authService.register(form);
            redirect.addAttribute("email", form.getEmail());
            redirect.addAttribute("type", "REGISTER");
            redirect.addFlashAttribute("message", emailSent
                    ? "Mã xác thực đã được gửi đến email của bạn."
                    : "Không gửi được email SMTP; hãy dùng mã OTP được in trên Console của server.");
            return "redirect:/verify-otp";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("form", form);
            model.addAttribute("error", exception.getMessage());
            return "auth/register";
        } catch (MailException exception) {
            logger.warn("Failed to send registration OTP email", exception);
            model.addAttribute("form", form);
            model.addAttribute("error", "Không gửi được mã OTP qua email: " + rootCauseMessage(exception));
            return "auth/register";
        } catch (DataAccessException exception) {
            logger.error("Database failure during registration", exception);
            model.addAttribute("form", form);
            model.addAttribute("error", "Lỗi cơ sở dữ liệu khi đăng ký: " + rootCauseMessage(exception));
            return "auth/register";
        } catch (IllegalStateException exception) {
            logger.error("Registration could not continue because application data is inconsistent", exception);
            model.addAttribute("form", form);
            model.addAttribute("error", exception.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/verify-otp")
    public String verifyOtp(@RequestParam String email, @RequestParam(defaultValue = "REGISTER") String type,
                            Model model) {
        VerifyOtpDTO form = new VerifyOtpDTO();
        form.setEmail(email);
        model.addAttribute("form", form);
        model.addAttribute("email", email);
        model.addAttribute("type", type);
        return "auth/verify-otp";
    }

    @PostMapping("/verify-otp")
    public String verifyOtp(@Valid VerifyOtpDTO form, BindingResult result,
                            @RequestParam(defaultValue = "REGISTER") String type,
                            Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("email", form.getEmail());
            model.addAttribute("type", type);
            return "auth/verify-otp";
        }
        if ("REGISTER".equals(type) && authService.verifyRegister(form)) {
            redirect.addFlashAttribute("message", "Tài khoản đã được xác thực. Bạn có thể đăng nhập.");
            return "redirect:/login";
        }
        if ("RESET_PASSWORD".equals(type) && authService.verifyResetOtp(form)) {
            redirect.addFlashAttribute("email", form.getEmail());
            redirect.addFlashAttribute("otp", form.getOtp());
            return "redirect:/reset-password";
        }
        model.addAttribute("email", form.getEmail());
        model.addAttribute("type", type);
        model.addAttribute("error", "OTP không hợp lệ, đã hết hạn hoặc vượt quá số lần thử.");
        return "auth/verify-otp";
    }

    @PostMapping("/resend-register-otp")
    public String resendRegisterOtp(@RequestParam String email, RedirectAttributes redirect) {
        try {
            boolean emailSent = authService.resendRegisterOtp(email);
            redirect.addFlashAttribute("message", emailSent
                    ? "Mã xác thực mới đã được gửi."
                    : "Không gửi được email SMTP; hãy dùng mã OTP được in trên Console của server.");
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        } catch (MailException exception) {
            logger.warn("Failed to resend registration OTP email", exception);
            redirect.addFlashAttribute("error", "Không gửi được mã OTP qua email: " + rootCauseMessage(exception));
        }
        redirect.addAttribute("email", email);
        redirect.addAttribute("type", "REGISTER");
        return "redirect:/verify-otp";
    }

    @GetMapping("/forgot-password")
    public String forgotPassword(Model model) {
        model.addAttribute("form", new ForgotPasswordDTO());
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotPassword(@Valid ForgotPasswordDTO form, BindingResult result,
                                 Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("form", form);
            return "auth/forgot-password";
        }
        try {
            boolean emailSent = authService.forgotPassword(form.getEmail());
            redirect.addAttribute("email", form.getEmail());
            redirect.addAttribute("type", "RESET_PASSWORD");
            redirect.addFlashAttribute("message", emailSent
                    ? "Nếu email có tài khoản, mã OTP đã được gửi."
                    : "Không gửi được email SMTP; hãy dùng mã OTP được in trên Console của server.");
            return "redirect:/verify-otp";
        } catch (MailException exception) {
            logger.warn("Failed to send password-reset OTP email", exception);
            model.addAttribute("form", form);
            model.addAttribute("error", "Không gửi được mã OTP qua email: " + rootCauseMessage(exception));
            return "auth/forgot-password";
        }
    }

    @GetMapping("/reset-password")
    public String resetPassword(Model model) {
        ResetPasswordDTO form = new ResetPasswordDTO();
        Object email = model.asMap().get("email");
        Object otp = model.asMap().get("otp");
        if (email != null) form.setEmail(email.toString());
        if (otp != null) form.setOtp(otp.toString());
        model.addAttribute("form", form);
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(@Valid ResetPasswordDTO form, BindingResult result,
                                Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("form", form);
            return "auth/reset-password";
        }
        try {
            authService.resetPassword(form);
            redirect.addFlashAttribute("message", "Mật khẩu đã được cập nhật.");
            return "redirect:/login";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("form", form);
            model.addAttribute("error", exception.getMessage());
            return "auth/reset-password";
        }
    }

    private String rootCauseMessage(Throwable exception) {
        Throwable cause = exception;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return StringUtils.hasText(cause.getMessage()) ? cause.getMessage() : exception.getMessage();
    }
}
