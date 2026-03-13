package org.example.refund;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class RefundDtos {

    private RefundDtos() {
    }

    public record RefundRequest(
            @NotNull Long orderId,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotBlank String reason
    ) {
    }

    public record RefundView(
            Long id,
            Long orderId,
            String refundNo,
            BigDecimal amount,
            String status,
            String reason
    ) {
    }
}
