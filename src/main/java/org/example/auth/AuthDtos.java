package org.example.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 4, max = 32) String username,
            @NotBlank @Size(min = 6, max = 64) String password,
            @NotBlank String phone
    ) {
    }

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank String username,
            @NotBlank @Size(min = 6, max = 64) String newPassword
    ) {
    }

    public record AuthResult(
            Long userId,
            String username,
            String role,
            String token
    ) {
    }
}
