package vn.iotstar.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.User;
import vn.iotstar.repository.RoleRepository;
import vn.iotstar.repository.UserRepository;

@Configuration
public class DataInitializer {
    @Bean
    CommandLineRunner initializeRolesAndAdmin(
            RoleRepository roles,
            UserRepository users,
            PasswordEncoder encoder,
            @Value("${app.admin.username:}") String username,
            @Value("${app.admin.email:24110042@student.hcmute.edu.vn}") String email,
            @Value("${app.admin.password:}") String password,
            @Value("${app.admin.full-name:Shop Administrator}") String fullName) {
        return args -> {
            roles.findByName("ROLE_USER").orElseGet(() -> roles.save(new Role("ROLE_USER")));
            Role adminRole = roles.findByName("ROLE_ADMIN")
                    .orElseGet(() -> roles.save(new Role("ROLE_ADMIN")));

            if (!StringUtils.hasText(username) || !StringUtils.hasText(email) || !StringUtils.hasText(password)) {
                return;
            }
            User existingAdmin = users.findByUsername(username).orElse(null);
            if (existingAdmin != null && email.equalsIgnoreCase(existingAdmin.getEmail())
                    && existingAdmin.getRole() != null
                    && "ROLE_ADMIN".equals(existingAdmin.getRole().getName())) {
                return;
            }
            if (existingAdmin != null || users.findByUsernameOrEmail(username, username).isPresent()
                    || users.findByUsernameOrEmail(email, email).isPresent()) {
                throw new IllegalStateException("Configured default admin username/email conflicts with an existing account.");
            }
            User admin = new User();
            admin.setUsername(username);
            admin.setEmail(email.trim().toLowerCase(java.util.Locale.ROOT));
            admin.setPassword(encoder.encode(password));
            admin.setFullName(fullName);
            admin.setEnabled(true);
            admin.setRole(adminRole);
            users.save(admin);
        };
    }
}
