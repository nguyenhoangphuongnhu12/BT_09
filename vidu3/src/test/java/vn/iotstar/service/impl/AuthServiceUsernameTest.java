package vn.iotstar.service.impl;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.iotstar.dto.RegisterDTO;
import vn.iotstar.dto.VerifyOtpDTO;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.User;
import vn.iotstar.repository.RoleRepository;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.service.OtpService;
import vn.iotstar.service.UserService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceUsernameTest {
    @Test
    void registersTrimmedVietnameseUsernameWithoutChangingItsSpelling() {
        UserRepository users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        OtpService otpService = mock(OtpService.class);
        UserService userService = mock(UserService.class);
        AuthServiceImpl service = new AuthServiceImpl(users, roles, encoder, otpService, userService);
        Role userRole = new Role("ROLE_USER");
        RegisterDTO request = new RegisterDTO();
        request.setUsername("  Phương Như  ");
        request.setEmail("phuong@example.com");
        request.setPassword("secret1");
        request.setConfirmPassword("secret1");
        request.setFullName("Phương Như");

        when(users.findByUsername("Phương Như")).thenReturn(Optional.empty());
        when(users.findByEmail("phuong@example.com")).thenReturn(Optional.empty());
        when(users.existsByUsernameOrEmail("Phương Như", "Phương Như")).thenReturn(false);
        when(users.existsByUsernameOrEmail("phuong@example.com", "phuong@example.com")).thenReturn(false);
        when(roles.findByName("ROLE_USER")).thenReturn(Optional.of(userRole));
        when(encoder.encode("secret1")).thenReturn("encoded");
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(otpService.createAndSend("phuong@example.com", "REGISTER")).thenReturn(true);

        org.junit.jupiter.api.Assertions.assertTrue(service.register(request));

        var savedUser = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(users).save(savedUser.capture());
        assertEquals("Phương Như", savedUser.getValue().getUsername());
        verify(otpService).clearForEmail("phuong@example.com");
        verify(otpService).createAndSend("phuong@example.com", "REGISTER");
    }

    @Test
    void verifyingRegistrationOtpEnablesUserAndAssignsUserRole() {
        UserRepository users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        OtpService otpService = mock(OtpService.class);
        UserService userService = mock(UserService.class);
        AuthServiceImpl service = new AuthServiceImpl(users, roles, encoder, otpService, userService);
        User user = new User();
        user.setEmail("phuong@example.com");
        user.setEnabled(false);
        Role userRole = new Role("ROLE_USER");
        VerifyOtpDTO request = new VerifyOtpDTO();
        request.setEmail("PHUONG@example.com");
        request.setOtp("123456");

        when(users.findByEmail("phuong@example.com")).thenReturn(Optional.of(user));
        when(roles.findByName("ROLE_USER")).thenReturn(Optional.of(userRole));
        when(otpService.verify("phuong@example.com", "REGISTER", "123456", true)).thenReturn(true);

        assertTrue(service.verifyRegister(request));

        assertTrue(user.isEnabled());
        assertEquals(userRole, user.getRole());
        verify(users).save(user);
    }

    @Test
    void keepsPendingUserWhenOtpUsesConsoleFallback() {
        UserRepository users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        OtpService otpService = mock(OtpService.class);
        UserService userService = mock(UserService.class);
        AuthServiceImpl service = new AuthServiceImpl(users, roles, encoder, otpService, userService);
        RegisterDTO request = new RegisterDTO();
        request.setUsername("new-user");
        request.setEmail("person@example.com");
        request.setPassword("secret1");
        request.setConfirmPassword("secret1");
        request.setFullName("New User");

        when(users.findByUsername("new-user")).thenReturn(Optional.empty());
        when(users.findByEmail("person@example.com")).thenReturn(Optional.empty());
        when(users.existsByUsernameOrEmail("new-user", "new-user")).thenReturn(false);
        when(users.existsByUsernameOrEmail("person@example.com", "person@example.com")).thenReturn(false);
        when(roles.findByName("ROLE_USER")).thenReturn(Optional.of(new Role("ROLE_USER")));
        when(encoder.encode("secret1")).thenReturn("encoded");
        when(otpService.createAndSend("person@example.com", "REGISTER")).thenReturn(false);

        assertFalse(service.register(request));

        verify(users).save(any(User.class));
    }

    @Test
    void deletesDisabledPendingAccountBeforeReusingItsEmail() {
        UserRepository users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        OtpService otpService = mock(OtpService.class);
        UserService userService = mock(UserService.class);
        AuthServiceImpl service = new AuthServiceImpl(users, roles, encoder, otpService, userService);
        User pending = new User();
        pending.setId(42L);
        pending.setEmail("person@example.com");
        pending.setUsername("old-name");
        pending.setEnabled(false);
        pending.setRole(new Role("ROLE_USER"));
        RegisterDTO request = new RegisterDTO();
        request.setUsername("new-name");
        request.setEmail("person@example.com");
        request.setPassword("secret1");
        request.setConfirmPassword("secret1");
        request.setFullName("New Name");

        when(users.findByEmail("person@example.com")).thenReturn(Optional.of(pending));
        when(users.findByUsername("new-name")).thenReturn(Optional.empty());
        when(users.existsByUsernameOrEmail("new-name", "new-name")).thenReturn(false);
        when(users.existsByUsernameOrEmail("person@example.com", "person@example.com")).thenReturn(false);
        when(roles.findByName("ROLE_USER")).thenReturn(Optional.of(new Role("ROLE_USER")));
        when(encoder.encode("secret1")).thenReturn("encoded");
        when(otpService.createAndSend("person@example.com", "REGISTER")).thenReturn(true);

        assertTrue(service.register(request));

        verify(userService).delete(42L);
        verify(users).flush();
        verify(users).save(any(User.class));
        verify(otpService).clearForEmail("person@example.com");
    }

    @Test
    void doesNotDeleteDifferentDisabledAccountThatOwnsRequestedUsername() {
        UserRepository users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        OtpService otpService = mock(OtpService.class);
        UserService userService = mock(UserService.class);
        AuthServiceImpl service = new AuthServiceImpl(users, roles, encoder, otpService, userService);
        User pendingByEmail = new User();
        pendingByEmail.setId(1L);
        pendingByEmail.setEnabled(false);
        pendingByEmail.setRole(new Role("ROLE_USER"));
        User pendingByUsername = new User();
        pendingByUsername.setId(2L);
        pendingByUsername.setEnabled(false);
        pendingByUsername.setRole(new Role("ROLE_USER"));
        RegisterDTO request = new RegisterDTO();
        request.setUsername("held-name");
        request.setEmail("person@example.com");
        request.setPassword("secret1");
        request.setConfirmPassword("secret1");

        when(users.findByEmail("person@example.com")).thenReturn(Optional.of(pendingByEmail));
        when(users.findByUsername("held-name")).thenReturn(Optional.of(pendingByUsername));
        pendingByUsername.setEmail("other@example.com");
        when(otpService.hasActiveOtp("other@example.com", "REGISTER")).thenReturn(true);

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> service.register(request));

        verify(userService, never()).delete(any());
        verify(users, never()).save(any(User.class));
    }

    @Test
    void releasesUsernameHeldByDisabledAccountWhoseOtpExpired() {
        UserRepository users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        OtpService otpService = mock(OtpService.class);
        UserService userService = mock(UserService.class);
        AuthServiceImpl service = new AuthServiceImpl(users, roles, encoder, otpService, userService);
        User stale = new User();
        stale.setId(2L);
        stale.setEmail("old@example.com");
        stale.setEnabled(false);
        stale.setRole(new Role("ROLE_USER"));
        RegisterDTO request = new RegisterDTO();
        request.setUsername("held-name");
        request.setEmail("person@example.com");
        request.setPassword("secret1");
        request.setConfirmPassword("secret1");

        when(users.findByEmail("person@example.com")).thenReturn(Optional.empty());
        when(users.findByUsername("held-name")).thenReturn(Optional.of(stale));
        when(otpService.hasActiveOtp("old@example.com", "REGISTER")).thenReturn(false);
        when(roles.findByName("ROLE_USER")).thenReturn(Optional.of(new Role("ROLE_USER")));

        service.register(request);

        verify(userService).delete(2L);
        verify(users).save(any(User.class));
    }
}
