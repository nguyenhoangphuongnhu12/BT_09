package vn.iotstar.service.impl;

import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class EmailServiceImplTest {
    @Test
    void consoleFallbackPrintsOtpAndContinuesWhenSmtpFails() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new MailSendException("SMTP unavailable")).when(mailSender).send(any(SimpleMailMessage.class));
        EmailServiceImpl service = new EmailServiceImpl(mailSender, "user@gmail.com", "fake-app-password", true);
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try {
            System.setOut(new PrintStream(output));

            assertFalse(service.sendOtp("person@example.com", "123456", "REGISTER"));
        } finally {
            System.setOut(originalOut);
        }

        assertTrue(output.toString().contains("====== OTP CHO person@example.com LA: 123456 ======"));
    }

    @Test
    void throwsDeliveryFailureWhenFallbackIsDisabled() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new MailSendException("SMTP unavailable")).when(mailSender).send(any(SimpleMailMessage.class));
        EmailServiceImpl service = new EmailServiceImpl(mailSender, "user@gmail.com", "fake-app-password", false);

        assertThrows(MailSendException.class, () -> service.sendOtp("person@example.com", "123456", "REGISTER"));
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void missingCredentialsUseEnabledFallbackWithoutAttemptingSmtp() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EmailServiceImpl service = new EmailServiceImpl(mailSender, "", "", true);

        assertFalse(service.sendOtp("person@example.com", "123456", "REGISTER"));

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }
}
