package com.bookshelf.service;

import com.bookshelf.dto.AuthDtos.*;
import com.bookshelf.enums.Role;
import com.bookshelf.model.User;
import com.bookshelf.repository.UserRepository;
import com.bookshelf.security.JwtUtil;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;

    @Mock
    private PasswordEncoder encoder;

    @Mock
    private AuthenticationManager auth;

    @Mock
    private JwtUtil jwt;

    @InjectMocks
    private AuthService service;

    @Test
    void registerShouldCreateMemberAccount() {
        when(users.existsByEmail("test@example.com")).thenReturn(false);
        when(encoder.encode("password123")).thenReturn("encrypted-password");
        when(users.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(jwt.generateToken("test@example.com", "MEMBER"))
                .thenReturn("test-jwt-token");

        RegisterRequest request = new RegisterRequest(
                " Test User ",
                "TEST@example.com",
                "password123"
        );

        AuthResponse response = service.register(request);

        assertEquals("test-jwt-token", response.token());
        assertEquals("Bearer", response.tokenType());
        assertEquals("Test User", response.user().name());
        assertEquals("test@example.com", response.user().email());
        assertEquals("MEMBER", response.user().role());

        verify(encoder).encode("password123");
        verify(users).save(any(User.class));
    }

    @Test
    void registerShouldRejectDuplicateEmail() {
        when(users.existsByEmail("test@example.com")).thenReturn(true);

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "TEST@example.com",
                "password123"
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.register(request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(users, never()).save(any(User.class));
    }

    @Test
    void loginShouldSucceedWithValidCredentials() {
        User user = new User(
                "Test User",
                "test@example.com",
                "encrypted-password",
                Role.MEMBER
        );

        when(auth.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(null);

        when(users.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(jwt.generateToken("test@example.com", "MEMBER"))
                .thenReturn("valid-jwt-token");

        LoginRequest request = new LoginRequest("TEST@example.com", "password123");

        AuthResponse response = service.login(request);

        assertEquals("valid-jwt-token", response.token());
        assertEquals("test@example.com", response.user().email());

        verify(auth).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void loginShouldRejectInvalidCredentials() {
        when(auth.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        LoginRequest request = new LoginRequest("test@example.com", "wrongpassword");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.login(request)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verify(users, never()).findByEmail(any());
    }
}
