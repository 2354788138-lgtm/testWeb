package org.example.cart;

import org.example.common.BusinessException;
import org.example.common.UserSession;
import org.example.common.UserSessionService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CartService {

    private final JdbcTemplate jdbcTemplate;
    private final UserSessionService userSessionService;

    public CartService(JdbcTemplate jdbcTemplate, UserSessionService userSessionService) {
        this.jdbcTemplate = jdbcTemplate;
        this.userSessionService = userSessionService;
    }

    public List<CartDtos.CartItemView> list(String authHeader) {
        UserSession user = userSessionService.requireUser(authHeader);
        return jdbcTemplate.query("""
                        SELECT ci.id, ci.product_id, p.name AS product_name, ci.quantity, ci.checked, p.price,
                               (p.price * ci.quantity) AS subtotal
                        FROM cart_items ci
                        JOIN products p ON p.id = ci.product_id
                        WHERE ci.user_id = ?
                        ORDER BY ci.id DESC
                        """,
                (rs, rowNum) -> new CartDtos.CartItemView(
                        rs.getLong("id"),
                        rs.getLong("product_id"),
                        rs.getString("product_name"),
                        rs.getInt("quantity"),
                        rs.getBoolean("checked"),
                        rs.getBigDecimal("price"),
                        rs.getBigDecimal("subtotal")
                ),
                user.userId()
        );
    }

    @Transactional
    public void add(String authHeader, CartDtos.AddCartItemRequest request) {
        UserSession user = userSessionService.requireUser(authHeader);
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products WHERE id = ? AND status = 'ACTIVE'",
                Integer.class,
                request.productId()
        );
        if (exists == null || exists == 0) {
            throw new BusinessException("PRODUCT_NOT_FOUND", "Product not found");
        }
        Integer count = jdbcTemplate.queryForObject("""
                        SELECT COUNT(*)
                        FROM cart_items
                        WHERE user_id = ? AND product_id = ?
                        """,
                Integer.class,
                user.userId(),
                request.productId()
        );
        if (count != null && count > 0) {
            jdbcTemplate.update("""
                            UPDATE cart_items
                            SET quantity = quantity + ?, checked = TRUE
                            WHERE user_id = ? AND product_id = ?
                            """,
                    request.quantity(),
                    user.userId(),
                    request.productId()
            );
        } else {
            jdbcTemplate.update("""
                            INSERT INTO cart_items (user_id, product_id, quantity, checked)
                            VALUES (?, ?, ?, TRUE)
                            """,
                    user.userId(),
                    request.productId(),
                    request.quantity()
            );
        }
    }

    @Transactional
    public void update(String authHeader, Long cartItemId, CartDtos.UpdateCartItemRequest request) {
        UserSession user = userSessionService.requireUser(authHeader);
        int updated = jdbcTemplate.update("""
                        UPDATE cart_items
                        SET quantity = ?, checked = ?
                        WHERE id = ? AND user_id = ?
                        """,
                request.quantity(),
                request.checked(),
                cartItemId,
                user.userId()
        );
        if (updated == 0) {
            throw new BusinessException("CART_ITEM_NOT_FOUND", "Cart item not found");
        }
    }

    @Transactional
    public void delete(String authHeader, Long cartItemId) {
        UserSession user = userSessionService.requireUser(authHeader);
        int updated = jdbcTemplate.update("DELETE FROM cart_items WHERE id = ? AND user_id = ?", cartItemId, user.userId());
        if (updated == 0) {
            throw new BusinessException("CART_ITEM_NOT_FOUND", "Cart item not found");
        }
    }
}
