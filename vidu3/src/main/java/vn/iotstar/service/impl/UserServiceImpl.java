package vn.iotstar.service.impl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.UserDTO;
import vn.iotstar.entity.User;
import vn.iotstar.mapper.UserMapper;
import vn.iotstar.entity.Product;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.repository.RoleRepository;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.service.OtpService;
import vn.iotstar.service.UserService;

import java.util.List;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final ProductRepository products;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;

    public UserServiceImpl(UserRepository users, RoleRepository roles, ProductRepository products,
                           UserMapper mapper, PasswordEncoder passwordEncoder, OtpService otpService) {
        this.users = users;
        this.roles = roles;
        this.products = products;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDTO> search(String keyword, Pageable pageable) {
        return users.search(blankToNull(keyword), pageable).map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserDTO> findById(Long id) {
        return users.findById(id).map(this::toDto);
    }

    @Override
    @Transactional
    public UserDTO create(UserDTO dto) {
        ensureUnique(dto, null);
        User user = mapper.toEntity(dto);
        user.setUsername(normalizeUsername(dto.getUsername()));
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu cho tài khoản mới.");
        }
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setEmail(normalizeEmail(dto.getEmail()));
        user.setEnabled(dto.isEnabled());
        user.setImages(dto.getImages());
        user.setRole(roles.findByName(roleName(dto)).orElseThrow(() -> new IllegalArgumentException("Vai trò không hợp lệ.")));
        return toDto(users.save(user));
    }

    @Override
    @Transactional
    public UserDTO update(Long id, UserDTO dto) {
        User user = users.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));
        ensureUnique(dto, id);
        user.setUsername(normalizeUsername(dto.getUsername()));
        user.setEmail(normalizeEmail(dto.getEmail()));
        user.setFullName(dto.getFullName());
        user.setImages(dto.getImages());
        user.setEnabled(dto.isEnabled());
        user.setRole(roles.findByName(roleName(dto)).orElseThrow(() -> new IllegalArgumentException("Vai trò không hợp lệ.")));
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        return toDto(user);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        User user = users.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));
        List<Product> ownedProducts = products.findAllByUserId(id);
        if (!ownedProducts.isEmpty()) {
            User admin = users.findFirstByRole_NameAndIdNotOrderByIdAsc("ROLE_ADMIN", id)
                    .orElseThrow(() -> new IllegalStateException(
                            "Không thể xóa người dùng vì không có quản trị viên khác để nhận sản phẩm."));
            ownedProducts.forEach(product -> product.setUser(admin));
            products.saveAllAndFlush(ownedProducts);
        }
        otpService.clearForEmail(user.getEmail());
        users.delete(user);
    }

    @Override
    @Transactional
    public void toggleEnabled(Long id) {
        User user = users.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));
        user.setEnabled(!user.isEnabled());
    }

    @Override
    @Transactional
    public void updateProfile(Long id, String fullName, String email) {
        User user = users.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));
        String normalizedEmail = normalizeEmail(email);
        users.findByEmail(normalizedEmail)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("Email đã được đăng ký.");
                });
        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
    }

    @Override
    @Transactional
    public void changePassword(Long id, String currentPassword, String newPassword) {
        User user = users.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
    }

    @Override
    public long countUsers() {
        return users.count();
    }

    private UserDTO toDto(User user) {
        UserDTO dto = mapper.toDto(user);
        dto.setProductCount(products.countByUserId(user.getId()));
        return dto;
    }

    private void ensureUnique(UserDTO dto, Long currentId) {
        String username = normalizeUsername(dto.getUsername());
        users.findByUsernameOrEmail(username, username).filter(u -> !u.getId().equals(currentId))
                .ifPresent(u -> { throw new IllegalArgumentException("Tên đăng nhập đã được sử dụng."); });
        String email = normalizeEmail(dto.getEmail());
        users.findByUsernameOrEmail(email, email).filter(u -> !u.getId().equals(currentId))
                .ifPresent(u -> { throw new IllegalArgumentException("Email đã được đăng ký."); });
    }

    private String roleName(UserDTO dto) {
        return dto.getRoleName() == null || dto.getRoleName().isBlank() ? "ROLE_USER" : dto.getRoleName();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private String normalizeUsername(String username) {
        if (username == null) {
            throw new IllegalArgumentException("Tên đăng nhập không được để trống.");
        }
        return username.trim();
    }
}
