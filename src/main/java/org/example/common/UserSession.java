package org.example.common;

public record UserSession(
        Long userId,
        String username,
        Role role
) {
}
