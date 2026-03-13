package org.example.order;

import org.example.common.BusinessException;
import org.example.common.IdGenerator;
import org.example.common.UserSession;
import org.example.common.UserSessionService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {

    private final JdbcTemplate jdbcTemplate;
    private final UserSessionService userSessionService;

    public OrderService(JdbcTemplate jdbcTemplate, UserSessionService userSessionService) {
        this.jdbcTemplate = jdbcTemplate;
        this.userSessionService = userSessionService;
    }

    @Transactional
    public OrderDtos.OrderView createOrder(String authHeader, OrderDtos.CreateOrderRequest request) {
        UserSession user = userSessionService.requireUser(authHeader);
        if (request.idempotencyKey() != null && !request.idempotencyKey().isBlank()) {
            List<Long> existing = jdbcTemplate.query("""
                            SELECT id
                            FROM orders
                            WHERE user_id = ? AND idempotency_key = ?
                            """,
                    (rs, rowNum) -> rs.getLong("id"),
                    user.userId(),
                    request.idempotencyKey()
            );
            if (!existing.isEmpty()) {
                return getUserOrder(authHeader, existing.getFirst());
            }
        }

        List<CartLine> cartLines = jdbcTemplate.query("""
                        SELECT ci.id, ci.product_id, ci.quantity, p.name, p.price
                        FROM cart_items ci
                        JOIN products p ON p.id = ci.product_id
                        WHERE ci.user_id = ? AND ci.checked = TRUE
                        ORDER BY ci.id
                        """,
                (rs, rowNum) -> new CartLine(
                        rs.getLong("id"),
                        rs.getLong("product_id"),
                        rs.getInt("quantity"),
                        rs.getString("name"),
                        rs.getBigDecimal("price")
                ),
                user.userId()
        );
        if (cartLines.isEmpty()) {
            throw new BusinessException("EMPTY_CART", "No checked items in cart");
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        for (CartLine line : cartLines) {
            int updated = jdbcTemplate.update("""
                            UPDATE products
                            SET stock = stock - ?, reserved_stock = reserved_stock + ?, version = version + 1
                            WHERE id = ? AND status = 'ACTIVE' AND stock >= ?
                            """,
                    line.quantity(),
                    line.quantity(),
                    line.productId(),
                    line.quantity()
            );
            if (updated == 0) {
                throw new BusinessException("INSUFFICIENT_STOCK", "Insufficient stock for product " + line.productName());
            }
            totalAmount = totalAmount.add(line.price().multiply(BigDecimal.valueOf(line.quantity())));
        }

        String orderNo = IdGenerator.orderNo();
        jdbcTemplate.update("""
                        INSERT INTO orders (
                            order_no, user_id, total_amount, order_status, payment_status, fulfillment_status, refund_status,
                            receiver_name, receiver_phone, address, idempotency_key
                        ) VALUES (?, ?, ?, 'CREATED', 'UNPAID', 'PENDING', 'NONE', ?, ?, ?, ?)
                        """,
                orderNo,
                user.userId(),
                totalAmount,
                request.receiverName(),
                request.receiverPhone(),
                request.address(),
                request.idempotencyKey()
        );
        Long orderId = jdbcTemplate.queryForObject("SELECT id FROM orders WHERE order_no = ?", Long.class, orderNo);
        for (CartLine line : cartLines) {
            jdbcTemplate.update("""
                            INSERT INTO order_items (order_id, product_id, product_name, quantity, unit_price, subtotal)
                            VALUES (?, ?, ?, ?, ?, ?)
                            """,
                    orderId,
                    line.productId(),
                    line.productName(),
                    line.quantity(),
                    line.price(),
                    line.price().multiply(BigDecimal.valueOf(line.quantity()))
            );
            jdbcTemplate.update("DELETE FROM cart_items WHERE id = ?", line.cartItemId());
        }
        logOperation(user.username(), "CREATE_ORDER", orderNo, "Created order from checked cart items");
        return getUserOrder(authHeader, orderId);
    }

    public List<OrderDtos.OrderView> listUserOrders(String authHeader) {
        UserSession user = userSessionService.requireUser(authHeader);
        List<Long> orderIds = jdbcTemplate.query("SELECT id FROM orders WHERE user_id = ? ORDER BY id DESC",
                (rs, rowNum) -> rs.getLong("id"), user.userId());
        return orderIds.stream().map(this::getOrderView).toList();
    }

    public OrderDtos.OrderView getUserOrder(String authHeader, Long orderId) {
        UserSession user = userSessionService.requireUser(authHeader);
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE id = ? AND user_id = ?",
                Integer.class, orderId, user.userId());
        if (count == null || count == 0) {
            throw new BusinessException("ORDER_NOT_FOUND", "Order not found");
        }
        return getOrderView(orderId);
    }

    @Transactional
    public void cancelOrder(String authHeader, Long orderId) {
        UserSession user = userSessionService.requireUser(authHeader);
        Map<String, Object> order = jdbcTemplate.query("""
                        SELECT order_no, order_status, payment_status
                        FROM orders
                        WHERE id = ? AND user_id = ?
                        """,
                rs -> rs.next() ? Map.of(
                        "orderNo", rs.getString("order_no"),
                        "orderStatus", rs.getString("order_status"),
                        "paymentStatus", rs.getString("payment_status")
                ) : Map.of(),
                orderId,
                user.userId()
        );
        if (order.isEmpty()) {
            throw new BusinessException("ORDER_NOT_FOUND", "Order not found");
        }
        if (!"CREATED".equals(order.get("orderStatus")) || !"UNPAID".equals(order.get("paymentStatus"))) {
            throw new BusinessException("ORDER_CANNOT_CANCEL", "Only unpaid created orders can be cancelled");
        }

        restoreStock(orderId);
        jdbcTemplate.update("""
                        UPDATE orders
                        SET order_status = 'CANCELLED', payment_status = 'CANCELLED', updated_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        """,
                orderId
        );
        logOperation(user.username(), "CANCEL_ORDER", (String) order.get("orderNo"), "Cancelled unpaid order");
    }

    public List<OrderDtos.OrderView> listAllOrders(String authHeader) {
        userSessionService.requireAdmin(authHeader);
        List<Long> orderIds = jdbcTemplate.query("SELECT id FROM orders ORDER BY id DESC", (rs, rowNum) -> rs.getLong("id"));
        return orderIds.stream().map(this::getOrderView).toList();
    }

    @Transactional
    public void shipOrder(String authHeader, Long orderId, String trackingNo) {
        UserSession admin = userSessionService.requireAdmin(authHeader);
        int updated = jdbcTemplate.update("""
                        UPDATE orders
                        SET fulfillment_status = 'SHIPPED', order_status = 'FULFILLING', tracking_no = ?, updated_at = CURRENT_TIMESTAMP
                        WHERE id = ? AND payment_status = 'PAID'
                        """,
                trackingNo,
                orderId
        );
        if (updated == 0) {
            throw new BusinessException("ORDER_CANNOT_SHIP", "Only paid orders can be shipped");
        }
        logOperation(admin.username(), "SHIP_ORDER", String.valueOf(orderId), "Tracking no: " + trackingNo);
    }

    @Transactional
    public void markDelivered(String authHeader, Long orderId) {
        UserSession user = userSessionService.requireUser(authHeader);
        int updated = jdbcTemplate.update("""
                        UPDATE orders
                        SET fulfillment_status = 'DELIVERED', order_status = 'COMPLETED', updated_at = CURRENT_TIMESTAMP
                        WHERE id = ? AND user_id = ? AND fulfillment_status = 'SHIPPED'
                        """,
                orderId,
                user.userId()
        );
        if (updated == 0) {
            throw new BusinessException("ORDER_NOT_DELIVERABLE", "Only shipped orders can be confirmed");
        }
        logOperation(user.username(), "CONFIRM_DELIVERY", String.valueOf(orderId), "Order completed");
    }

    @Transactional
    public void markPaid(Long orderId, String scenario) {
        int updated = jdbcTemplate.update("""
                        UPDATE orders
                        SET payment_status = 'PAID', order_status = 'PAID', updated_at = CURRENT_TIMESTAMP
                        WHERE id = ? AND payment_status <> 'PAID'
                        """,
                orderId
        );
        if (updated > 0) {
            jdbcTemplate.update("""
                            UPDATE products p
                            JOIN order_items oi ON oi.product_id = p.id
                            SET p.reserved_stock = GREATEST(p.reserved_stock - oi.quantity, 0)
                            WHERE oi.order_id = ?
                            """,
                    orderId
            );
        }
        logOperation("SYSTEM", "PAY_ORDER", String.valueOf(orderId), "Scenario: " + scenario);
    }

    @Transactional
    public void markPaymentFailed(Long orderId, String scenario) {
        int updated = jdbcTemplate.update("""
                        UPDATE orders
                        SET payment_status = 'FAILED', updated_at = CURRENT_TIMESTAMP
                        WHERE id = ? AND payment_status = 'UNPAID'
                        """,
                orderId
        );
        if (updated == 0) {
            return;
        }
        logOperation("SYSTEM", "PAYMENT_FAILED", String.valueOf(orderId), "Scenario: " + scenario);
    }

    @Transactional
    public void approveRefund(String operator, Long orderId) {
        restoreStock(orderId);
        jdbcTemplate.update("""
                        UPDATE orders
                        SET refund_status = 'APPROVED', payment_status = 'REFUNDED', order_status = 'REFUNDED', updated_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        """,
                orderId
        );
        logOperation(operator, "APPROVE_REFUND", String.valueOf(orderId), "Refund approved");
    }

    private void restoreStock(Long orderId) {
        jdbcTemplate.update("""
                        UPDATE products p
                        JOIN order_items oi ON oi.product_id = p.id
                        SET p.stock = p.stock + oi.quantity,
                            p.reserved_stock = GREATEST(p.reserved_stock - oi.quantity, 0)
                        WHERE oi.order_id = ?
                        """,
                orderId
        );
    }

    private OrderDtos.OrderView getOrderView(Long orderId) {
        Map<String, Object> order = jdbcTemplate.query("""
                        SELECT id, order_no, total_amount, order_status, payment_status, fulfillment_status, refund_status,
                               receiver_name, receiver_phone, address
                        FROM orders
                        WHERE id = ?
                        """,
                rs -> rs.next() ? mapRow(rs) : Map.of(),
                orderId
        );
        if (order.isEmpty()) {
            throw new BusinessException("ORDER_NOT_FOUND", "Order not found");
        }
        List<OrderDtos.OrderItemView> items = jdbcTemplate.query("""
                        SELECT product_id, product_name, quantity, unit_price, subtotal
                        FROM order_items
                        WHERE order_id = ?
                        ORDER BY id
                        """,
                (rs, rowNum) -> new OrderDtos.OrderItemView(
                        rs.getLong("product_id"),
                        rs.getString("product_name"),
                        rs.getInt("quantity"),
                        rs.getBigDecimal("unit_price"),
                        rs.getBigDecimal("subtotal")
                ),
                orderId
        );
        return new OrderDtos.OrderView(
                ((Number) order.get("id")).longValue(),
                (String) order.get("orderNo"),
                (BigDecimal) order.get("totalAmount"),
                (String) order.get("orderStatus"),
                (String) order.get("paymentStatus"),
                (String) order.get("fulfillmentStatus"),
                (String) order.get("refundStatus"),
                (String) order.get("receiverName"),
                (String) order.get("receiverPhone"),
                (String) order.get("address"),
                items
        );
    }

    private Map<String, Object> mapRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", rs.getLong("id"));
        row.put("orderNo", rs.getString("order_no"));
        row.put("totalAmount", rs.getBigDecimal("total_amount"));
        row.put("orderStatus", rs.getString("order_status"));
        row.put("paymentStatus", rs.getString("payment_status"));
        row.put("fulfillmentStatus", rs.getString("fulfillment_status"));
        row.put("refundStatus", rs.getString("refund_status"));
        row.put("receiverName", rs.getString("receiver_name"));
        row.put("receiverPhone", rs.getString("receiver_phone"));
        row.put("address", rs.getString("address"));
        return row;
    }

    private void logOperation(String operator, String action, String target, String detail) {
        jdbcTemplate.update("""
                        INSERT INTO operation_logs (operator, action, target, detail)
                        VALUES (?, ?, ?, ?)
                        """,
                operator,
                action,
                target,
                detail
        );
    }

    private record CartLine(
            Long cartItemId,
            Long productId,
            Integer quantity,
            String productName,
            BigDecimal price
    ) {
    }
}
