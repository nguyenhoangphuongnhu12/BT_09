package vn.iotstar.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import vn.iotstar.entity.OtpToken;
import vn.iotstar.repository.OtpTokenRepository;
import vn.iotstar.service.EmailService;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OtpServiceImplTest {
    private OtpTokenRepository tokenRepository;
    private EmailService emailService;
    private BCryptPasswordEncoder passwordEncoder;
    private OtpServiceImpl otpService;

    @BeforeEach
    void setUp() {
        tokenRepository = mock(OtpTokenRepository.class);
        emailService = mock(EmailService.class);
        passwordEncoder = new BCryptPasswordEncoder();
        otpService = new OtpServiceImpl(tokenRepository, passwordEncoder, emailService);
    }

    @Test
    void createAndSendStoresOnlyHashedSixDigitOtpWithFiveMinuteExpiry() {
        LocalDateTime before = LocalDateTime.now();
        when(emailService.sendOtp(eq("person@example.com"), anyString(), eq("REGISTER"))).thenReturn(true);
        assertTrue(otpService.createAndSend("person@example.com", "REGISTER"));
        LocalDateTime after = LocalDateTime.now();

        ArgumentCaptor<OtpToken> tokenCaptor = ArgumentCaptor.forClass(OtpToken.class);
        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(tokenRepository).deleteByEmailAndType("person@example.com", "REGISTER");
        verify(tokenRepository).save(tokenCaptor.capture());
        verify(emailService).sendOtp(eq("person@example.com"), otpCaptor.capture(), eq("REGISTER"));

        OtpToken token = tokenCaptor.getValue();
        String otp = otpCaptor.getValue();
        assertTrue(otp.matches("\\d{6}"));
        assertTrue(passwordEncoder.matches(otp, token.getOtpHash()));
        assertNotEquals(otp, token.getOtpHash());
        assertEquals(0, token.getAttempts());
        assertFalse(token.isUsed());
        assertFalse(token.getCreatedAt().isBefore(before));
        assertFalse(token.getCreatedAt().isAfter(after));
        assertEquals(5, Duration.between(token.getCreatedAt(), token.getExpiresAt()).toMinutes());
    }

    @Test
    void keepsOtpSavedAndReportsFallbackWhenEmailServiceUsesConsoleFallback() {
        when(emailService.sendOtp(eq("person@example.com"), anyString(), eq("REGISTER"))).thenReturn(false);

        assertFalse(otpService.createAndSend("person@example.com", "REGISTER"));

        verify(tokenRepository).save(any(OtpToken.class));
    }

    @Test
    void clearForEmailRemovesTokensIgnoringEmailCaseAndWhitespace() {
        otpService.clearForEmail(" Person@Example.com ");

        verify(tokenRepository).deleteByEmailIgnoreCase("person@example.com");
    }

    @Test
    void verifyRejectsOtpAfterFiveIncorrectAttempts() {
        String correctOtp = "123456";
        OtpToken token = new OtpToken();
        token.setEmail("person@example.com");
        token.setType("RESET_PASSWORD");
        token.setOtpHash(passwordEncoder.encode(correctOtp));
        token.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        token.setAttempts(0);
        when(tokenRepository.findTopByEmailAndTypeAndUsedFalseOrderByCreatedAtDesc(
                "person@example.com", "RESET_PASSWORD")).thenReturn(Optional.of(token));

        for (int attempt = 0; attempt < 5; attempt++) {
            assertFalse(otpService.verify("person@example.com", "RESET_PASSWORD", "000000", true));
        }

        assertEquals(5, token.getAttempts());
        assertFalse(otpService.verify("person@example.com", "RESET_PASSWORD", correctOtp, true));
        verify(tokenRepository, times(5)).save(any(OtpToken.class));
    }

    @Test
    void verifyRejectsExpiredOtp() {
        OtpToken token = new OtpToken();
        token.setEmail("person@example.com");
        token.setType("REGISTER");
        token.setOtpHash(passwordEncoder.encode("123456"));
        token.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        token.setAttempts(0);
        when(tokenRepository.findTopByEmailAndTypeAndUsedFalseOrderByCreatedAtDesc(
                "person@example.com", "REGISTER")).thenReturn(Optional.of(token));

        assertFalse(otpService.verify("person@example.com", "REGISTER", "123456", true));
        assertEquals(0, token.getAttempts());
        verify(tokenRepository, never()).save(any(OtpToken.class));
    }
}
