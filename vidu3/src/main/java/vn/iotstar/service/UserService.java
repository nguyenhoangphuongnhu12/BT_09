package vn.iotstar.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.iotstar.dto.UserDTO;

import java.util.Optional;

public interface UserService {
    Page<UserDTO> search(String keyword, Pageable pageable);
    Optional<UserDTO> findById(Long id);
    UserDTO create(UserDTO user);
    UserDTO update(Long id, UserDTO user);
    void delete(Long id);
    void toggleEnabled(Long id);
    void updateProfile(Long id, String fullName, String email);
    void changePassword(Long id, String currentPassword, String newPassword);
    long countUsers();
}
