package vn.iotstar.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.iotstar.service.EmailService;

@Service
public class EmailServiceImpl implements EmailService {
    private static final Logger logger = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;
    private final String username;
    private final String password;
    private final boolean consoleFallbackEnabled;

    public EmailServiceImpl(
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String username,
            @Value("${spring.mail.password:}") String password,
            @Value("${app.otp.console-fallback-enabled:false}") boolean consoleFallbackEnabled) {
        this.mailSender = mailSender;
        this.username = username;
        this.password = password;
        this.consoleFallbackEnabled = consoleFallbackEnabled;
    }

    @Override
    public boolean sendOtp(String email, String otp, String type) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            return handleDeliveryFailure(new MailSendException(
                    "SMTP credentials are missing; configure MAIL_USERNAME and MAIL_PASSWORD."), email, otp);
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(username);
        message.setTo(email);
        message.setSubject("Shop - mã xác thực");
        message.setText("Mã OTP " + ("REGISTER".equals(type) ? "đăng ký" : "đặt lại mật khẩu")
                + " của bạn là: " + otp + "\nMã có hiệu lực trong 5 phút.");
        try {
            mailSender.send(message);
            return true;
        } catch (MailException exception) {
            return handleDeliveryFailure(exception, email, otp);
        }
    }

    private boolean handleDeliveryFailure(MailException exception, String email, String otp) {
        logger.error("OTP email delivery failed", exception);
        if (!consoleFallbackEnabled) {
            throw exception;
        }
        logger.warn("SMTP failed; OTP console fallback is enabled.");
        System.out.println("====== OTP CHO " + email + " LA: " + otp + " ======");
        return false;
    }
}
