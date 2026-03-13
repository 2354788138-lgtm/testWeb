package org.example.auth;

import org.example.common.BusinessException;
import org.example.common.Role;
import org.example.common.UserSession;
import org.example.common.UserSessionService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private final JdbcTemplate jdbcTemplate;
    private final UserSessionService userSessionService;

    public AuthService(JdbcTemplate jdbcTemplate, UserSessionService userSessionService) {
        this.jdbcTemplate = jdbcTemplate;
        this.userSessionService = userSessionService;
    }

    @Transactional
    public AuthDtos.AuthResult register(AuthDtos.RegisterRequest request) {
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE username = ?",
                Integer.class,
                request.username()
        );
        if (exists != null && exists > 0) {
            throw new BusinessException("USERNAME_EXISTS", "Username already exists");
        }

        String token = UUID.randomUUID().toString();
        jdbcTemplate.update("""
                        INSERT INTO users (username, password, role, phone, status, auth_token)
                        VALUES (?, ?, ?, ?, 'ACTIVE', ?)
                        """,
                request.username(),
                request.password(),
                Role.CUSTOMER.name(),
                request.phone(),
                token
        );

        Long userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE username = ?", Long.class, request.username());
        return new AuthDtos.AuthResult(userId, request.username(), Role.CUSTOMER.name(), token);
    }

    @Transactional
    public AuthDtos.AuthResult login(AuthDtos.LoginRequest request) {
        List<AuthDtos.AuthResult> results = jdbcTemplate.query("""
                        SELECT id, username, role
                        FROM users
                        WHERE username = ? AND password = ? AND status = 'ACTIVE'
                        """,
                (rs, rowNum) -> new AuthDtos.AuthResult(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("role"),
                        null
                ),
                request.username(),
                request.password()
        );
        if (results.isEmpty()) {
            throw new BusinessException("LOGIN_FAILED", "Invalid username or password");
        }

        AuthDtos.AuthResult found = results.getFirst();
        String token = UUID.randomUUID().toString();
        jdbcTemplate.update("UPDATE users SET auth_token = ? WHERE id = ?", token, found.userId());
        return new AuthDtos.AuthResult(found.userId(), found.username(), found.role(), token);
    }

    public UserSession currentUser(String authHeader) {
        return userSessionService.requireUser(authHeader);
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        int updated = jdbcTemplate.update("""
                        UPDATE users
                        SET password = ?
                        WHERE username = ?
                        """,
                request.newPassword(),
                request.username()
        );
        if (updated == 0) {
            throw new BusinessException("USER_NOT_FOUND", "User not found");
        }
    }

    @Transactional
    public void logout(String authHeader) {
        UserSession session = userSessionService.requireUser(authHeader);
        jdbcTemplate.update("UPDATE users SET auth_token = NULL WHERE id = ?", session.userId());
    }
}
