package vn.iotstar.service.impl;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.entity.OtpToken;
import vn.iotstar.repository.OtpTokenRepository;
import vn.iotstar.service.EmailService;
import vn.iotstar.service.OtpService;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class OtpServiceImpl implements OtpService {
    private static final int MAX_ATTEMPTS = 5;
    private static final int OTP_MINUTES = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public OtpServiceImpl(
            OtpTokenRepository tokenRepository, PasswordEncoder passwordEncoder, EmailService emailService) {
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public void clearForEmail(String email) {
        tokenRepository.deleteByEmailIgnoreCase(email.trim().toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    @Transactional
    public boolean createAndSend(String email, String type) {
        String otp = String.format("%06d", RANDOM.nextInt(1_000_000));
        tokenRepository.deleteByEmailAndType(email, type);
        OtpToken token = new OtpToken();
        token.setEmail(email);
        token.setOtpHash(passwordEncoder.encode(otp));
        token.setType(type);
        token.setCreatedAt(LocalDateTime.now());
        token.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_MINUTES));
        token.setAttempts(0);
        token.setUsed(false);
        tokenRepository.save(token);
        return emailService.sendOtp(email, otp, type);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasActiveOtp(String email, String type) {
        return tokenRepository.findTopByEmailAndTypeAndUsedFalseOrderByCreatedAtDesc(email, type)
                .filter(token -> token.getExpiresAt().isAfter(LocalDateTime.now())
                        && token.getAttempts() < MAX_ATTEMPTS)
                .isPresent();
    }

    @Override
    @Transactional
    public boolean verify(String email, String type, String otp, boolean consume) {
        OtpToken token = tokenRepository.findTopByEmailAndTypeAndUsedFalseOrderByCreatedAtDesc(email, type)
                .orElse(null);
        if (token == null || !token.getExpiresAt().isAfter(LocalDateTime.now())
                || token.getAttempts() >= MAX_ATTEMPTS) {
            return false;
        }
        if (!passwordEncoder.matches(otp, token.getOtpHash())) {
            token.setAttempts(token.getAttempts() + 1);
            tokenRepository.save(token);
            return false;
        }
        if (consume) {
            token.setUsed(true);
            tokenRepository.save(token);
        }
        return true;
    }
}
