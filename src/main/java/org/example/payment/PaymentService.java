package org.example.payment;

import org.example.common.BusinessException;
import org.example.common.IdGenerator;
import org.example.common.UserSession;
import org.example.common.UserSessionService;
import org.example.order.OrderService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PaymentService {

    private final JdbcTemplate jdbcTemplate;
    private final UserSessionService userSessionService;
    private final OrderService orderService;

    public PaymentService(JdbcTemplate jdbcTemplate, UserSessionService userSessionService, OrderService orderService) {
        this.jdbcTemplate = jdbcTemplate;
        this.userSessionService = userSessionService;
        this.orderService = orderService;
    }

    @Transactional
    public PaymentDtos.PaymentView pay(String authHeader, PaymentDtos.PayRequest request) {
        UserSession user = userSessionService.requireUser(authHeader);
        List<OrderPaymentInfo> orders = jdbcTemplate.query("""
                        SELECT total_amount, order_status, payment_status
                        FROM orders
                        WHERE id = ? AND user_id = ?
                        """,
                (rs, rowNum) -> new OrderPaymentInfo(
                        rs.getBigDecimal("total_amount"),
                        rs.getString("order_status"),
                        rs.getString("payment_status")
                ),
                request.orderId(),
                user.userId()
        );
        if (orders.isEmpty()) {
            throw new BusinessException("ORDER_NOT_FOUND", "Order not found");
        }
        OrderPaymentInfo order = orders.getFirst();
        if ("CANCELLED".equals(order.orderStatus()) || "REFUNDED".equals(order.orderStatus())) {
            throw new BusinessException("ORDER_NOT_PAYABLE", "Order is not payable");
        }
        if ("PAID".equals(order.paymentStatus())) {
            throw new BusinessException("ORDER_ALREADY_PAID", "Order already paid");
        }
        String paymentNo = IdGenerator.paymentNo();
        BigDecimal amount = order.totalAmount();
        String status = normalizeScenario(request.scenario());
        jdbcTemplate.update("""
                        INSERT INTO payments (order_id, payment_no, amount, status, scenario)
                        VALUES (?, ?, ?, ?, ?)
                        """,
                request.orderId(),
                paymentNo,
                amount,
                status,
                request.scenario()
        );

        switch (status) {
            case "PAID" -> orderService.markPaid(request.orderId(), request.scenario());
            case "FAILED" -> orderService.markPaymentFailed(request.orderId(), request.scenario());
            default -> {
            }
        }
        return new PaymentDtos.PaymentView(request.orderId(), paymentNo, amount, status, request.scenario());
    }

    @Transactional
    public PaymentDtos.PaymentView mockCallback(Long orderId, String scenario) {
        String status = normalizeScenario(scenario);
        BigDecimal amount = jdbcTemplate.queryForObject("SELECT total_amount FROM orders WHERE id = ?", BigDecimal.class, orderId);
        if (amount == null) {
            throw new BusinessException("ORDER_NOT_FOUND", "Order not found");
        }
        String paymentNo = IdGenerator.paymentNo();
        jdbcTemplate.update("""
                        INSERT INTO payments (order_id, payment_no, amount, status, scenario)
                        VALUES (?, ?, ?, ?, ?)
                        """,
                orderId,
                paymentNo,
                amount,
                status,
                "mock-" + scenario
        );
        if ("PAID".equals(status)) {
            orderService.markPaid(orderId, scenario);
        } else if ("FAILED".equals(status)) {
            orderService.markPaymentFailed(orderId, scenario);
        }
        return new PaymentDtos.PaymentView(orderId, paymentNo, amount, status, "mock-" + scenario);
    }

    private String normalizeScenario(String scenario) {
        return switch (scenario.toUpperCase()) {
            case "SUCCESS", "PAID" -> "PAID";
            case "FAIL", "FAILED" -> "FAILED";
            default -> "PENDING";
        };
    }

    private record OrderPaymentInfo(
            BigDecimal totalAmount,
            String orderStatus,
            String paymentStatus
    ) {
    }
}
