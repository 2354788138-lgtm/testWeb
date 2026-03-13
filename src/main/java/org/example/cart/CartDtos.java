package org.example.cart;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class CartDtos {

    private CartDtos() {
    }

    public record AddCartItemRequest(
            @NotNull Long productId,
            @NotNull @Min(1) Integer quantity
    ) {
    }

    public record UpdateCartItemRequest(
            @NotNull @Min(1) Integer quantity,
            @NotNull Boolean checked
    ) {
    }

    public record CartItemView(
            Long id,
            Long productId,
            String productName,
            Integer quantity,
            Boolean checked,
            BigDecimal price,
            BigDecimal subtotal
    ) {
    }
}
