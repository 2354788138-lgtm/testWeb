package org.example.admin;

import org.example.common.ApiResponse;
import org.example.common.UserSessionService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserSessionService userSessionService;
    private final JdbcTemplate jdbcTemplate;

    public AdminController(UserSessionService userSessionService, JdbcTemplate jdbcTemplate) {
        this.userSessionService = userSessionService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/dashboard")
    public ApiResponse<Map<String, Object>> dashboard(@RequestHeader("Authorization") String authorization) {
        userSessionService.requireAdmin(authorization);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("users", jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Integer.class));
        result.put("products", jdbcTemplate.queryForObject("SELECT COUNT(*) FROM products", Integer.class));
        result.put("orders", jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders", Integer.class));
        result.put("paidOrders", jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE payment_status = 'PAID'", Integer.class));
        result.put("pendingRefunds", jdbcTemplate.queryForObject("SELECT COUNT(*) FROM refunds WHERE status = 'APPLIED'", Integer.class));
        return ApiResponse.success(result);
    }

    @GetMapping("/logs")
    public ApiResponse<List<Map<String, Object>>> logs(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(defaultValue = "20") int limit
    ) {
        userSessionService.requireAdmin(authorization);
        int safeLimit = Math.max(1, Math.min(limit, 100));
        List<Map<String, Object>> logs = jdbcTemplate.query("""
                        SELECT id, operator, action, target, detail, created_at
                        FROM operation_logs
                        ORDER BY id DESC
                        LIMIT ?
                        """,
                (rs, rowNum) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", rs.getLong("id"));
                    row.put("operator", rs.getString("operator"));
                    row.put("action", rs.getString("action"));
                    row.put("target", rs.getString("target"));
                    row.put("detail", rs.getString("detail"));
                    row.put("createdAt", rs.getTimestamp("created_at").toString());
                    return row;
                },
                safeLimit
        );
        return ApiResponse.success(logs);
    }
}
