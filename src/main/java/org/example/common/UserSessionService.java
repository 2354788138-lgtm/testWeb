package org.example.common;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserSessionService {

    private final JdbcTemplate jdbcTemplate;

    public UserSessionService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public UserSession requireUser(String authHeader) {
        if (authHeader == null || authHeader.isBlank()) {
            throw new BusinessException("UNAUTHORIZED", "Missing auth token");
        }
        String token = authHeader.startsWith("Bearer ") ? authHeader.substring(7) : authHeader;
        List<UserSession> users = jdbcTemplate.query("""
                        SELECT id, username, role
                        FROM users
                        WHERE auth_token = ? AND status = 'ACTIVE'
                        """,
                (rs, rowNum) -> new UserSession(
                        rs.getLong("id"),
                        rs.getString("username"),
                        Role.valueOf(rs.getString("role"))
                ),
                token
        );
        if (users.isEmpty()) {
            throw new BusinessException("UNAUTHORIZED", "Invalid auth token");
        }
        return users.getFirst();
    }

    public UserSession requireAdmin(String authHeader) {
        UserSession session = requireUser(authHeader);
        if (session.role() == Role.CUSTOMER) {
            throw new BusinessException("FORBIDDEN", "Admin role required");
        }
        return session;
    }
}
