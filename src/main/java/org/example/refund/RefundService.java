package org.example.refund;

import org.example.common.BusinessException;
import org.example.common.IdGenerator;
import org.example.common.UserSession;
import org.example.common.UserSessionService;
import org.example.order.OrderService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RefundService {

    private final JdbcTemplate jdbcTemplate;
    private final UserSessionService userSessionService;
    private final OrderService orderService;

    public RefundService(JdbcTemplate jdbcTemplate, UserSessionService userSessionService, OrderService orderService) {
        this.jdbcTemplate = jdbcTemplate;
        this.userSessionService = userSessionService;
        this.orderService = orderService;
    }

    @Transactional
    public RefundDtos.RefundView apply(String authHeader, RefundDtos.RefundRequest request) {
        UserSession user = userSessionService.requireUser(authHeader);
        Integer count = jdbcTemplate.queryForObject("""
                        SELECT COUNT(*)
                        FROM orders
                        WHERE id = ? AND user_id = ? AND payment_status = 'PAID'
                        """,
                Integer.class,
                request.orderId(),
                user.userId()
        );
        if (count == null || count == 0) {
            throw new BusinessException("REFUND_NOT_ALLOWED", "Only paid orders can request refund");
        }
        Integer duplicate = jdbcTemplate.queryForObject("""
                        SELECT COUNT(*)
                        FROM refunds
                        WHERE order_id = ? AND status IN ('APPLIED', 'APPROVED')
                        """,
                Integer.class,
                request.orderId()
        );
        if (duplicate != null && duplicate > 0) {
            throw new BusinessException("REFUND_DUPLICATED", "Refund already exists for this order");
        }
        String refundNo = IdGenerator.refundNo();
        jdbcTemplate.update("""
                        INSERT INTO refunds (order_id, refund_no, amount, status, reason)
                        VALUES (?, ?, ?, 'APPLIED', ?)
                        """,
                request.orderId(),
                refundNo,
                request.amount(),
                request.reason()
        );
        jdbcTemplate.update("UPDATE orders SET refund_status = 'APPLIED', updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                request.orderId());
        Long refundId = jdbcTemplate.queryForObject("SELECT id FROM refunds WHERE refund_no = ?", Long.class, refundNo);
        return new RefundDtos.RefundView(refundId, request.orderId(), refundNo, request.amount(), "APPLIED", request.reason());
    }

    public List<RefundDtos.RefundView> list(String authHeader) {
        UserSession user = userSessionService.requireUser(authHeader);
        return jdbcTemplate.query("""
                        SELECT r.id, r.order_id, r.refund_no, r.amount, r.status, r.reason
                        FROM refunds r
                        JOIN orders o ON o.id = r.order_id
                        WHERE o.user_id = ?
                        ORDER BY r.id DESC
                        """,
                (rs, rowNum) -> new RefundDtos.RefundView(
                        rs.getLong("id"),
                        rs.getLong("order_id"),
                        rs.getString("refund_no"),
                        rs.getBigDecimal("amount"),
                        rs.getString("status"),
                        rs.getString("reason")
                ),
                user.userId()
        );
    }

    @Transactional
    public void approve(String authHeader, Long refundId) {
        UserSession admin = userSessionService.requireAdmin(authHeader);
        List<Long> orderIds = jdbcTemplate.query("""
                        SELECT order_id
                        FROM refunds
                        WHERE id = ? AND status = 'APPLIED'
                        """,
                (rs, rowNum) -> rs.getLong("order_id"),
                refundId
        );
        if (orderIds.isEmpty()) {
            throw new BusinessException("REFUND_NOT_FOUND", "Refund not found");
        }
        jdbcTemplate.update("""
                        UPDATE refunds
                        SET status = 'APPROVED', updated_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        """,
                refundId
        );
        orderService.approveRefund(admin.username(), orderIds.getFirst());
    }
}
