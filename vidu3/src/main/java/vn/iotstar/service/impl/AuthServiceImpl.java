package vn.iotstar.service.impl;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.RegisterDTO;
import vn.iotstar.dto.ResetPasswordDTO;
import vn.iotstar.dto.VerifyOtpDTO;
import vn.iotstar.entity.User;
import vn.iotstar.repository.RoleRepository;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.service.AuthService;
import vn.iotstar.service.OtpService;
import vn.iotstar.service.UserService;

@Service
public class AuthServiceImpl implements AuthService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final UserService userService;

    public AuthServiceImpl(
            UserRepository userRepository, RoleRepository roleRepository,
            PasswordEncoder passwordEncoder, OtpService otpService, UserService userService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
        this.userService = userService;
    }

    @Override
    @Transactional
    public boolean register(RegisterDTO request) {
        String username = request.getUsername().trim();
        String email = normalizeEmail(request.getEmail());
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }
        removePendingAccountForEmail(username, email);
        if (userRepository.existsByUsernameOrEmail(username, username)) {
            throw new IllegalArgumentException("Tên đăng nhập đã được sử dụng.");
        }
        if (userRepository.existsByUsernameOrEmail(email, email)) {
            throw new IllegalArgumentException("Email đã được đăng ký.");
        }
        otpService.clearForEmail(email);
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName());
        user.setEnabled(false);
        user.setRole(roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("Chưa khởi tạo vai trò ROLE_USER.")));
        userRepository.save(user);
        return otpService.createAndSend(user.getEmail(), "REGISTER");
    }

    private void removePendingAccountForEmail(String username, String email) {
        User emailOwner = userRepository.findByEmail(email).orElse(null);
        User usernameOwner = userRepository.findByUsername(username).orElse(null);

        if (emailOwner != null && emailOwner.isEnabled()) {
            throw new IllegalArgumentException("Email đã được đăng ký.");
        }
        if (usernameOwner != null && usernameOwner.isEnabled()) {
            throw new IllegalArgumentException("Tên đăng nhập đã được sử dụng.");
        }
        if (emailOwner != null && !isPendingUser(emailOwner)) {
            throw new IllegalArgumentException("Email đang được sử dụng bởi tài khoản quản trị.");
        }
        boolean usernameHeldByOtherAccount = usernameOwner != null
                && (emailOwner == null || !usernameOwner.getId().equals(emailOwner.getId()));
        if (usernameHeldByOtherAccount
                && (!isPendingUser(usernameOwner) || otpService.hasActiveOtp(usernameOwner.getEmail(), "REGISTER"))) {
            // Người khác đang đăng ký dở với username này và OTP còn hiệu lực: không được cướp.
            throw new IllegalArgumentException("Tên đăng nhập đã được sử dụng.");
        }

        // Tài khoản chưa xác thực (OTP không tới / đã hết hạn) không được giữ chỗ email/username mãi.
        if (emailOwner != null) {
            userService.delete(emailOwner.getId());
        }
        if (usernameHeldByOtherAccount) {
            userService.delete(usernameOwner.getId());
        }
        userRepository.flush();
    }

    private boolean isPendingUser(User user) {
        return !user.isEnabled()
                && (user.getRole() == null || "ROLE_USER".equals(user.getRole().getName()));
    }

    @Override
    @Transactional
    public boolean verifyRegister(VerifyOtpDTO request) {
        String email = normalizeEmail(request.getEmail());
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return false;
        }
        var userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("Chưa khởi tạo vai trò ROLE_USER."));
        if (!otpService.verify(email, "REGISTER", request.getOtp(), true)) {
            return false;
        }
        user.setRole(userRole);
        user.setEnabled(true);
        userRepository.save(user);
        return true;
    }

    @Override
    @Transactional
    public boolean resendRegisterOtp(String email) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản đăng ký."));
        if (user.isEnabled()) {
            throw new IllegalArgumentException("Tài khoản đã được xác thực.");
        }
        return otpService.createAndSend(normalizedEmail, "REGISTER");
    }

    @Override
    @Transactional
    public boolean forgotPassword(String email) {
        String normalizedEmail = normalizeEmail(email);
        return userRepository.findByEmail(normalizedEmail)
                .map(user -> otpService.createAndSend(normalizedEmail, "RESET_PASSWORD"))
                .orElse(true);
    }

    @Override
    public boolean verifyResetOtp(VerifyOtpDTO request) {
        return otpService.verify(normalizeEmail(request.getEmail()), "RESET_PASSWORD", request.getOtp(), false);
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordDTO request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }
        String email = normalizeEmail(request.getEmail());
        if (!otpService.verify(email, "RESET_PASSWORD", request.getOtp(), true)) {
            throw new IllegalArgumentException("OTP không hợp lệ, đã hết hạn hoặc vượt quá số lần thử.");
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
        user.setPassword(passwordEncoder.encode(request.getPassword()));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
