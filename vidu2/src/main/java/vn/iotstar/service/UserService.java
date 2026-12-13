package vn.iotstar.service;

import vn.iotstar.dto.UserDTO;

import java.util.Optional;

public interface UserService {
    Optional<UserDTO> findById(Long id);
}
