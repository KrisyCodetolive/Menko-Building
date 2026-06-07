package com.menko.building.infrastructure.security;

import com.menko.building.domain.port.out.TokenGeneratorPort;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock TokenGeneratorPort     tokenGenerator;
    @Mock UserDetailsServiceImpl userDetailsService;
    @Mock FilterChain            filterChain;

    @InjectMocks JwtAuthenticationFilter sut;

    private MockHttpServletRequest  request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        request  = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ===== valid token =====

    @Test
    void doFilter_validToken_setsAuthenticationInContext() throws Exception {
        UserDetails userDetails = buildUserDetails("1");
        request.addHeader("Authorization", "Bearer valid-token");

        when(tokenGenerator.isAccessTokenValid("valid-token")).thenReturn(true);
        when(tokenGenerator.extractUserIdFromToken("valid-token")).thenReturn(1L);
        when(userDetailsService.loadUserById(1L)).thenReturn(userDetails);

        sut.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("1");
        verify(filterChain).doFilter(request, response);
    }

    // ===== no header =====

    @Test
    void doFilter_noAuthHeader_doesNotSetAuthentication() throws Exception {
        sut.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(tokenGenerator);
    }

    // ===== missing Bearer prefix =====

    @Test
    void doFilter_tokenWithoutBearerPrefix_doesNotSetAuthentication() throws Exception {
        request.addHeader("Authorization", "Basic dXNlcjpwYXNz");

        sut.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(tokenGenerator);
    }

    // ===== invalid token =====

    @Test
    void doFilter_invalidToken_doesNotSetAuthentication() throws Exception {
        request.addHeader("Authorization", "Bearer invalid-token");
        when(tokenGenerator.isAccessTokenValid("invalid-token")).thenReturn(false);

        sut.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    // ===== always calls chain =====

    @Test
    void doFilter_alwaysCallsFilterChain() throws Exception {
        request.addHeader("Authorization", "Bearer expired");
        when(tokenGenerator.isAccessTokenValid("expired")).thenReturn(false);

        sut.doFilter(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(request, response);
    }

    // ===== user not found (null userId) =====

    @Test
    void doFilter_nullUserId_doesNotSetAuthentication() throws Exception {
        request.addHeader("Authorization", "Bearer valid-token");
        when(tokenGenerator.isAccessTokenValid("valid-token")).thenReturn(true);
        when(tokenGenerator.extractUserIdFromToken("valid-token")).thenReturn(null);

        sut.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(userDetailsService);
    }

    // ===== helper =====

    private UserDetails buildUserDetails(String username) {
        return User.withUsername(username)
                .password("hash")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_CHEF_CHANTIER")))
                .build();
    }
}
