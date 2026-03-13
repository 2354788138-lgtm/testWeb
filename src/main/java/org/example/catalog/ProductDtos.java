package org.example.catalog;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record ProductView(
            Long id,
            String name,
            String sku,
            String category,
            String description,
            BigDecimal price,
            Integer stock,
            String status
    ) {
    }

    public record ProductUpsertRequest(
            @NotBlank String name,
            @NotBlank String sku,
            @NotBlank String category,
            @NotBlank String description,
            @NotNull @DecimalMin("0.01") BigDecimal price,
            @NotNull @Min(0) Integer stock,
            @NotBlank String status
    ) {
    }

    public record StockAdjustRequest(
            @NotNull @Min(1) Integer delta,
            @NotBlank String reason
    ) {
    }
}
