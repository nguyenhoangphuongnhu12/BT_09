package vn.iotstar.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.iotstar.dto.UserDTO;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.User;
import vn.iotstar.mapper.UserMapper;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.repository.RoleRepository;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.service.OtpService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceProfileTest {
    @Mock private UserRepository users;
    @Mock private RoleRepository roles;
    @Mock private ProductRepository products;
    @Mock private UserMapper mapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private OtpService otpService;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl(users, roles, products, mapper, passwordEncoder, otpService);
    }

    @Test
    void updatesProfileAndNormalizesEmail() {
        User user = user(4L, "old@example.com", "hashed");
        when(users.findById(4L)).thenReturn(Optional.of(user));
        when(users.findByEmail("new@example.com")).thenReturn(Optional.empty());

        service.updateProfile(4L, " Updated Name ", "NEW@example.com");

        assertEquals("Updated Name", user.getFullName());
        assertEquals("new@example.com", user.getEmail());
    }

    @Test
    void rejectsChangingToAnotherUsersEmail() {
        User user = user(4L, "old@example.com", "hashed");
        User other = user(5L, "taken@example.com", "hashed");
        when(users.findById(4L)).thenReturn(Optional.of(user));
        when(users.findByEmail("taken@example.com")).thenReturn(Optional.of(other));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateProfile(4L, "Updated Name", "taken@example.com"));
    }

    @Test
    void checksCurrentPasswordAndEncodesNewPassword() {
        User user = user(4L, "user@example.com", "old-hash");
        when(users.findById(4L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old-password", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

        service.changePassword(4L, "old-password", "new-password");

        assertEquals("new-hash", user.getPassword());
        verify(passwordEncoder).encode("new-password");
    }

    @Test
    void createsAdminManagedUserWithTrimmedVietnameseUsernameUnchangedOtherwise() {
        User entity = user(7L, "phuong@example.com", "encoded");
        UserDTO request = new UserDTO();
        request.setUsername("  Phương Như  ");
        request.setEmail("phuong@example.com");
        request.setFullName("Phương Như");
        request.setPassword("secret1");
        request.setRoleName("ROLE_USER");
        when(users.findByUsernameOrEmail("Phương Như", "Phương Như")).thenReturn(Optional.empty());
        when(users.findByUsernameOrEmail("phuong@example.com", "phuong@example.com")).thenReturn(Optional.empty());
        when(mapper.toEntity(request)).thenReturn(entity);
        when(mapper.toDto(entity)).thenReturn(new UserDTO());
        when(passwordEncoder.encode("secret1")).thenReturn("encoded");
        when(roles.findByName("ROLE_USER")).thenReturn(Optional.of(new Role("ROLE_USER")));
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(products.countByUserId(7L)).thenReturn(0L);

        service.create(request);

        assertEquals("Phương Như", entity.getUsername());
    }

    private User user(Long id, String email, String password) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setPassword(password);
        return user;
    }
}
