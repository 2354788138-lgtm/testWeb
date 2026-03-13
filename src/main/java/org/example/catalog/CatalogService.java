package org.example.catalog;

import org.example.common.BusinessException;
import org.example.common.UserSessionService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CatalogService {

    private final JdbcTemplate jdbcTemplate;
    private final UserSessionService userSessionService;

    public CatalogService(JdbcTemplate jdbcTemplate, UserSessionService userSessionService) {
        this.jdbcTemplate = jdbcTemplate;
        this.userSessionService = userSessionService;
    }

    public List<ProductDtos.ProductView> listProducts(String keyword, boolean includeInactive) {
        String sql = """
                SELECT id, name, sku, category, description, price, stock, status
                FROM products
                WHERE (? IS NULL OR name LIKE CONCAT('%', ?, '%') OR sku LIKE CONCAT('%', ?, '%'))
                  AND (? = TRUE OR status = 'ACTIVE')
                ORDER BY id DESC
                """;
        return jdbcTemplate.query(sql,
                (rs, rowNum) -> new ProductDtos.ProductView(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getString("sku"),
                        rs.getString("category"),
                        rs.getString("description"),
                        rs.getBigDecimal("price"),
                        rs.getInt("stock"),
                        rs.getString("status")
                ),
                keyword,
                keyword,
                keyword,
                includeInactive
        );
    }

    public ProductDtos.ProductView getProduct(Long id) {
        List<ProductDtos.ProductView> products = jdbcTemplate.query("""
                        SELECT id, name, sku, category, description, price, stock, status
                        FROM products
                        WHERE id = ?
                        """,
                (rs, rowNum) -> new ProductDtos.ProductView(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getString("sku"),
                        rs.getString("category"),
                        rs.getString("description"),
                        rs.getBigDecimal("price"),
                        rs.getInt("stock"),
                        rs.getString("status")
                ),
                id
        );
        if (products.isEmpty()) {
            throw new BusinessException("PRODUCT_NOT_FOUND", "Product not found");
        }
        return products.getFirst();
    }

    @Transactional
    public ProductDtos.ProductView adjustStock(String authHeader, Long id, ProductDtos.StockAdjustRequest request) {
        var admin = userSessionService.requireAdmin(authHeader);
        int updated = jdbcTemplate.update("""
                        UPDATE products
                        SET stock = stock + ?, version = version + 1
                        WHERE id = ?
                        """,
                request.delta(),
                id
        );
        if (updated == 0) {
            throw new BusinessException("PRODUCT_NOT_FOUND", "Product not found");
        }
        jdbcTemplate.update("""
                        INSERT INTO operation_logs (operator, action, target, detail)
                        VALUES (?, 'ADJUST_STOCK', ?, ?)
                        """,
                admin.username(),
                "PRODUCT:" + id,
                "delta=" + request.delta() + ", reason=" + request.reason()
        );
        return getProduct(id);
    }

    @Transactional
    public ProductDtos.ProductView upsertProduct(String authHeader, Long id, ProductDtos.ProductUpsertRequest request) {
        userSessionService.requireAdmin(authHeader);
        if (id == null) {
            jdbcTemplate.update("""
                            INSERT INTO products (name, sku, category, description, price, stock, reserved_stock, status, version)
                            VALUES (?, ?, ?, ?, ?, ?, 0, ?, 0)
                            """,
                    request.name(),
                    request.sku(),
                    request.category(),
                    request.description(),
                    request.price(),
                    request.stock(),
                    request.status()
            );
            Long newId = jdbcTemplate.queryForObject("SELECT id FROM products WHERE sku = ?", Long.class, request.sku());
            return getProduct(newId);
        }

        int updated = jdbcTemplate.update("""
                        UPDATE products
                        SET name = ?, sku = ?, category = ?, description = ?, price = ?, stock = ?, status = ?
                        WHERE id = ?
                        """,
                request.name(),
                request.sku(),
                request.category(),
                request.description(),
                request.price(),
                request.stock(),
                request.status(),
                id
        );
        if (updated == 0) {
            throw new BusinessException("PRODUCT_NOT_FOUND", "Product not found");
        }
        return getProduct(id);
    }
}
