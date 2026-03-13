package org.example.order;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record CreateOrderRequest(
            String idempotencyKey,
            @NotBlank String receiverName,
            @NotBlank String receiverPhone,
            @NotBlank String address
    ) {
    }

    public record OrderItemView(
            Long productId,
            String productName,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal
    ) {
    }

    public record OrderView(
            Long id,
            String orderNo,
            BigDecimal totalAmount,
            String orderStatus,
            String paymentStatus,
            String fulfillmentStatus,
            String refundStatus,
            String receiverName,
            String receiverPhone,
            String address,
            List<OrderItemView> items
    ) {
    }
}
