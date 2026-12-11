package com.bookshelf.dto;

import jakarta.validation.constraints.*;

public class AuthDtos {
    public record RegisterRequest(
            @NotBlank @Size(max = 80) String name,
            @Email @NotBlank String email,
            @Size(min = 8, max = 72) String password) {}

    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password) {}

    public record AuthResponse(String token, String tokenType, UserResponse user) {}

    public record UserResponse(Long id, String name, String email, String role) {}
}
