package vn.iotstar;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.User;
import vn.iotstar.repository.RoleRepository;
import vn.iotstar.repository.UserRepository;

@SpringBootApplication
public class Vidu2Application {

    public static void main(String[] args) {
        SpringApplication.run(Vidu2Application.class, args);
    }

    @Bean
    CommandLineRunner initializeSampleUser(
            RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            Role userRole = roleRepository.findByName("ROLE_USER")
                    .orElseGet(() -> roleRepository.save(new Role("ROLE_USER")));

            if (userRepository.findByUsername("user01").isEmpty()) {
                User user = new User();
                user.setUsername("user01");
                user.setEmail("user01@gmail.com");
                user.setPassword(passwordEncoder.encode("123456"));
                user.setFullName("Nguyễn Hữu Trung");
                user.setImages("/images/user.png");
                user.setEnabled(true);
                user.setRole(userRole);
                userRepository.save(user);
            }
        };
    }
}
