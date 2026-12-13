package vn.iotstar.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import vn.iotstar.repository.UserRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String identifier = username.trim();
        String emailIdentifier = identifier.toLowerCase(java.util.Locale.ROOT);
        return new CustomUserDetails(userRepository.findByUsername(identifier)
                .or(() -> userRepository.findByEmail(emailIdentifier))
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy người dùng: " + username)));
    }
}
