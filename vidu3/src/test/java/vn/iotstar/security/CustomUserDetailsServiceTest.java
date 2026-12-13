package vn.iotstar.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.User;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.security.CustomUserDetails;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomUserDetailsServiceTest {
    private final UserRepository userRepository = mock(UserRepository.class);
    private final CustomUserDetailsService service = new CustomUserDetailsService(userRepository);

    @Test
    void loadsAccountByEitherUsernameOrEmail() {
        User user = new User();
        user.setId(42L);
        user.setUsername("sample-user");
        user.setEmail("sample@example.com");
        user.setFullName("Sample User");
        user.setPassword("encoded-password");
        user.setEnabled(true);
        user.setRole(new Role("ROLE_USER"));
        when(userRepository.findByUsername("sample@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("sample@example.com")).thenReturn(Optional.of(user));

        UserDetails result = service.loadUserByUsername("sample@example.com");

        assertInstanceOf(CustomUserDetails.class, result);
        assertEquals(42L, ((CustomUserDetails) result).getId());
        assertEquals("sample-user", result.getUsername());
        assertEquals("sample@example.com", ((CustomUserDetails) result).getEmail());
        verify(userRepository).findByUsername("sample@example.com");
        verify(userRepository).findByEmail("sample@example.com");
    }

    @Test
    void loadsAccountByUsername() {
        User user = new User();
        user.setUsername("sample-user");
        user.setEmail("sample@example.com");
        user.setRole(new Role("ROLE_USER"));
        when(userRepository.findByUsername("sample-user")).thenReturn(Optional.of(user));

        assertEquals("sample-user", service.loadUserByUsername("sample-user").getUsername());
    }

    @Test
    void trimsLoginAndPreservesVietnameseUsernameForLookup() {
        User user = new User();
        user.setUsername("Phương Như");
        user.setEmail("sample@example.com");
        user.setRole(new Role("ROLE_USER"));
        when(userRepository.findByUsername("Phương Như")).thenReturn(Optional.of(user));

        assertEquals("Phương Như", service.loadUserByUsername("  Phương Như  ").getUsername());
    }

    @Test
    void rejectsUnknownLoginIdentifier() {
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("unknown")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("unknown"));
    }
}
