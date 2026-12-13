package vn.iotstar.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.iotstar.entity.Product;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.User;
import vn.iotstar.mapper.UserMapper;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.repository.RoleRepository;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.service.OtpService;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceDeletionTest {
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
    void transfersProductsAndClearsEmailTokensBeforeDeletingUser() {
        User user = user(4L, "former@example.com", "ROLE_USER");
        User admin = user(1L, "admin@example.com", "ROLE_ADMIN");
        Product product = new Product();
        product.setUser(user);

        when(users.findById(4L)).thenReturn(Optional.of(user));
        when(products.findAllByUserId(4L)).thenReturn(List.of(product));
        when(users.findFirstByRole_NameAndIdNotOrderByIdAsc("ROLE_ADMIN", 4L))
                .thenReturn(Optional.of(admin));

        service.delete(4L);

        assertSame(admin, product.getUser());
        verify(products).saveAllAndFlush(List.of(product));
        verify(otpService).clearForEmail("former@example.com");
        verify(users).delete(user);
    }

    @Test
    void refusesToDeleteProductOwnerWhenNoOtherAdminCanReceiveProducts() {
        User user = user(4L, "former@example.com", "ROLE_ADMIN");
        Product product = new Product();
        product.setUser(user);

        when(users.findById(4L)).thenReturn(Optional.of(user));
        when(products.findAllByUserId(4L)).thenReturn(List.of(product));
        when(users.findFirstByRole_NameAndIdNotOrderByIdAsc("ROLE_ADMIN", 4L))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> service.delete(4L));

        assertEquals("Không thể xóa người dùng vì không có quản trị viên khác để nhận sản phẩm.",
                exception.getMessage());
        verify(products, never()).saveAllAndFlush(anyList());
        verify(otpService, never()).clearForEmail(anyString());
        verify(users, never()).delete(any(User.class));
    }

    private User user(Long id, String email, String roleName) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setRole(new Role(roleName));
        return user;
    }
}
