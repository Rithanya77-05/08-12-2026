package com.bookshelf.security;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtFilterTest {

    @Mock
    private JwtUtil jwt;

    @Mock
    private CustomUserDetailsService users;

    @Mock
    private FilterChain chain;

    private JwtFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        filter = new JwtFilter(jwt, users);
    }

    @Test
    void invalidTokenShouldReturn401() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer invalid-token");

        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwt.extractEmail("invalid-token"))
                .thenThrow(new IllegalArgumentException("Invalid token"));

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("Invalid or expired token"));

        verify(chain, never()).doFilter(request, response);
    }

    @Test
    void validTokenShouldAuthenticateUser() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");

        MockHttpServletResponse response = new MockHttpServletResponse();

        UserDetails details = User.withUsername("member@test.com")
                .password("password")
                .roles("MEMBER")
                .build();

        when(jwt.extractEmail("valid-token")).thenReturn("member@test.com");
        when(jwt.isValid("valid-token", "member@test.com")).thenReturn(true);
        when(users.loadUserByUsername("member@test.com")).thenReturn(details);

        filter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());

        verify(chain).doFilter(request, response);

        SecurityContextHolder.clearContext();
    }
}
