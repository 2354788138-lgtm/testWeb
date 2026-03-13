package org.example.testsupport;

import org.example.common.ApiResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/test-support")
public class TestSupportController {

    private final JdbcTemplate jdbcTemplate;

    public TestSupportController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostMapping("/reset-demo")
    @Transactional
    public ApiResponse<Void> resetDemo() {
        jdbcTemplate.update("DELETE FROM refunds");
        jdbcTemplate.update("DELETE FROM payments");
        jdbcTemplate.update("DELETE FROM order_items");
        jdbcTemplate.update("DELETE FROM orders");
        jdbcTemplate.update("DELETE FROM cart_items");
        jdbcTemplate.update("DELETE FROM operation_logs");
        jdbcTemplate.update("UPDATE users SET auth_token = NULL WHERE role = 'CUSTOMER'");
        jdbcTemplate.update("""
                        UPDATE products
                        SET stock = CASE sku
                            WHEN 'SKU-001' THEN 120
                            WHEN 'SKU-002' THEN 80
                            ELSE stock
                        END,
                        reserved_stock = 0,
                        status = 'ACTIVE'
                        """);
        return ApiResponse.successMessage("Demo data reset");
    }

    @PostMapping("/seed-products")
    public ApiResponse<Void> seedProducts(@RequestParam(defaultValue = "10") int count) {
        for (int i = 0; i < count; i++) {
            String sku = "BULK-" + (1000 + i);
            Integer exists = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM products WHERE sku = ?", Integer.class, sku);
            if (exists != null && exists > 0) {
                continue;
            }
            jdbcTemplate.update("""
                            INSERT INTO products (name, sku, category, description, price, stock, reserved_stock, status, version)
                            VALUES (?, ?, 'PRESSURE', ?, 19.90, 999, 0, 'ACTIVE', 0)
                            """,
                    "Pressure Product " + i,
                    sku,
                    "Generated for pressure testing " + i
            );
        }
        return ApiResponse.successMessage("Products seeded");
    }
}
