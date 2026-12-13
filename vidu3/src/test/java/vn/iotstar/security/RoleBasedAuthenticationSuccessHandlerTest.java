package vn.iotstar.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RoleBasedAuthenticationSuccessHandlerTest {
    private final RoleBasedAuthenticationSuccessHandler handler = new RoleBasedAuthenticationSuccessHandler();

    @Test
    void redirectsAdminToAdminDashboard() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContextPath("/shop");
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(request, response, authentication("ROLE_ADMIN"));

        assertEquals("/shop/admin/dashboard", response.getRedirectedUrl());
    }

    @Test
    void redirectsUserToStorefront() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(request, response, authentication("ROLE_USER"));

        assertEquals("/home", response.getRedirectedUrl());
    }

    private UsernamePasswordAuthenticationToken authentication(String role) {
        return new UsernamePasswordAuthenticationToken(
                "account", "credentials", List.of(new SimpleGrantedAuthority(role)));
    }
}
