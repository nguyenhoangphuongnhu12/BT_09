package vn.iotstar.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.User;
import vn.iotstar.repository.RoleRepository;
import vn.iotstar.repository.UserRepository;

import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public DataInitializer(
            RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_EMAIL:24110042@student.hcmute.edu.vn}") String adminEmail,
            @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role userRole = findOrCreateRole("USER");
        Role adminRole = findOrCreateRole("ADMIN");

        if (adminPassword != null && !adminPassword.isBlank()) {
            createUserIfMissing(adminEmail, "Nguyễn Hoàng Phương Như", adminPassword, adminRole, true);
        }
        createUserIfMissing("user@hcmute.edu.vn", "Nguyen Van A", "123456", userRole, true);
        createUserIfMissing("locked@hcmute.edu.vn", "Tai Khoan Bi Khoa", "123456", userRole, false);
    }

    private Role findOrCreateRole(String name) {
        return roleRepository.findByNameIgnoreCase(name)
                .map(role -> {
                    if (!name.equals(role.getName())) {
                        role.setName(name);
                        return roleRepository.save(role);
                    }
                    return role;
                })
                .orElseGet(() -> roleRepository.save(new Role(name)));
    }

    private void createUserIfMissing(
            String email, String fullName, String rawPassword, Role role, boolean enabled) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        User user = new User();
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setEnabled(enabled);
        user.setCreatedAt(LocalDateTime.now());
        userRepository.save(user);
    }
}
