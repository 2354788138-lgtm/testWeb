package org.example.user;

import org.example.common.BusinessException;
import org.example.common.UserSession;
import org.example.common.UserSessionService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final JdbcTemplate jdbcTemplate;
    private final UserSessionService userSessionService;

    public UserService(JdbcTemplate jdbcTemplate, UserSessionService userSessionService) {
        this.jdbcTemplate = jdbcTemplate;
        this.userSessionService = userSessionService;
    }

    public UserDtos.ProfileView profile(String authHeader) {
        UserSession user = userSessionService.requireUser(authHeader);
        return jdbcTemplate.query("""
                        SELECT id, username, role, phone, status
                        FROM users
                        WHERE id = ?
                        """,
                rs -> rs.next()
                        ? new UserDtos.ProfileView(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("role"),
                        rs.getString("phone"),
                        rs.getString("status")
                )
                        : null,
                user.userId()
        );
    }

    @Transactional
    public UserDtos.ProfileView updateProfile(String authHeader, UserDtos.UpdateProfileRequest request) {
        UserSession user = userSessionService.requireUser(authHeader);
        jdbcTemplate.update("UPDATE users SET phone = ? WHERE id = ?", request.phone(), user.userId());
        return profile(authHeader);
    }

    public List<UserDtos.AddressView> addresses(String authHeader) {
        UserSession user = userSessionService.requireUser(authHeader);
        return jdbcTemplate.query("""
                        SELECT id, receiver_name, receiver_phone, province, city, detail_address, is_default
                        FROM user_addresses
                        WHERE user_id = ?
                        ORDER BY is_default DESC, id DESC
                        """,
                (rs, rowNum) -> new UserDtos.AddressView(
                        rs.getLong("id"),
                        rs.getString("receiver_name"),
                        rs.getString("receiver_phone"),
                        rs.getString("province"),
                        rs.getString("city"),
                        rs.getString("detail_address"),
                        rs.getBoolean("is_default")
                ),
                user.userId()
        );
    }

    @Transactional
    public UserDtos.AddressView createAddress(String authHeader, UserDtos.AddressRequest request) {
        UserSession user = userSessionService.requireUser(authHeader);
        if (request.isDefault()) {
            jdbcTemplate.update("UPDATE user_addresses SET is_default = FALSE WHERE user_id = ?", user.userId());
        }
        jdbcTemplate.update("""
                        INSERT INTO user_addresses (user_id, receiver_name, receiver_phone, province, city, detail_address, is_default)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """,
                user.userId(),
                request.receiverName(),
                request.receiverPhone(),
                request.province(),
                request.city(),
                request.detailAddress(),
                request.isDefault()
        );
        Long id = jdbcTemplate.queryForObject("SELECT MAX(id) FROM user_addresses WHERE user_id = ?", Long.class, user.userId());
        return getAddress(user.userId(), id);
    }

    @Transactional
    public UserDtos.AddressView updateAddress(String authHeader, Long addressId, UserDtos.AddressRequest request) {
        UserSession user = userSessionService.requireUser(authHeader);
        if (request.isDefault()) {
            jdbcTemplate.update("UPDATE user_addresses SET is_default = FALSE WHERE user_id = ?", user.userId());
        }
        int updated = jdbcTemplate.update("""
                        UPDATE user_addresses
                        SET receiver_name = ?, receiver_phone = ?, province = ?, city = ?, detail_address = ?, is_default = ?
                        WHERE id = ? AND user_id = ?
                        """,
                request.receiverName(),
                request.receiverPhone(),
                request.province(),
                request.city(),
                request.detailAddress(),
                request.isDefault(),
                addressId,
                user.userId()
        );
        if (updated == 0) {
            throw new BusinessException("ADDRESS_NOT_FOUND", "Address not found");
        }
        return getAddress(user.userId(), addressId);
    }

    @Transactional
    public void deleteAddress(String authHeader, Long addressId) {
        UserSession user = userSessionService.requireUser(authHeader);
        int deleted = jdbcTemplate.update("DELETE FROM user_addresses WHERE id = ? AND user_id = ?", addressId, user.userId());
        if (deleted == 0) {
            throw new BusinessException("ADDRESS_NOT_FOUND", "Address not found");
        }
    }

    private UserDtos.AddressView getAddress(Long userId, Long addressId) {
        UserDtos.AddressView result = jdbcTemplate.query("""
                        SELECT id, receiver_name, receiver_phone, province, city, detail_address, is_default
                        FROM user_addresses
                        WHERE id = ? AND user_id = ?
                        """,
                rs -> rs.next()
                        ? new UserDtos.AddressView(
                        rs.getLong("id"),
                        rs.getString("receiver_name"),
                        rs.getString("receiver_phone"),
                        rs.getString("province"),
                        rs.getString("city"),
                        rs.getString("detail_address"),
                        rs.getBoolean("is_default")
                )
                        : null,
                addressId,
                userId
        );
        if (result == null) {
            throw new BusinessException("ADDRESS_NOT_FOUND", "Address not found");
        }
        return result;
    }
}
