package com.eventhub.security;

import com.eventhub.model.Role;
import com.eventhub.service.JwtService;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private JwtService jwtService;
    private JwtAuthenticationFilter jwtFilter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private FilterChain filterChain;

    @BeforeEach
    void setUp() {

        SecurityContextHolder.clearContext();

        jwtService = mock(JwtService.class);

        jwtFilter = new JwtAuthenticationFilter(jwtService);

        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        filterChain = mock(FilterChain.class);
    }

    @AfterEach
    void tearDown() {

        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldAuthenticateUserWithValidToken()
            throws Exception {

        String token = "valid-user-token";

        request.addHeader(
                "Authorization",
                "Bearer " + token
        );

        when(jwtService.isTokenValid(token))
                .thenReturn(true);

        when(jwtService.extractEmail(token))
                .thenReturn("test@example.com");

        when(jwtService.extractRole(token))
                .thenReturn(Role.USER);

        jwtFilter.doFilter(
                request,
                response,
                filterChain
        );

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        assertNotNull(authentication);

        assertTrue(authentication.isAuthenticated());

        assertEquals(
                "test@example.com",
                authentication.getName()
        );

        assertTrue(
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_USER"))
        );

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldAuthenticateAdminWithValidToken()
            throws Exception {

        String token = "valid-admin-token";

        request.addHeader(
                "Authorization",
                "Bearer " + token
        );

        when(jwtService.isTokenValid(token))
                .thenReturn(true);

        when(jwtService.extractEmail(token))
                .thenReturn("admin@example.com");

        when(jwtService.extractRole(token))
                .thenReturn(Role.ADMIN);

        jwtFilter.doFilter(
                request,
                response,
                filterChain
        );

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        assertNotNull(authentication);

        assertTrue(authentication.isAuthenticated());

        assertEquals(
                "admin@example.com",
                authentication.getName()
        );

        assertTrue(
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_ADMIN"))
        );

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldNotAuthenticateWhenTokenIsMissing()
            throws Exception {

        jwtFilter.doFilter(
                request,
                response,
                filterChain
        );

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        verifyNoInteractions(jwtService);

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldNotAuthenticateWhenTokenIsInvalid()
            throws Exception {

        String token = "invalid-token";

        request.addHeader(
                "Authorization",
                "Bearer " + token
        );

        when(jwtService.isTokenValid(token))
                .thenReturn(false);

        jwtFilter.doFilter(
                request,
                response,
                filterChain
        );

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldIgnoreInvalidAuthorizationHeader()
            throws Exception {

        request.addHeader(
                "Authorization",
                "Basic invalid-token"
        );

        jwtFilter.doFilter(
                request,
                response,
                filterChain
        );

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        verifyNoInteractions(jwtService);

        verify(filterChain).doFilter(request, response);
    }
}