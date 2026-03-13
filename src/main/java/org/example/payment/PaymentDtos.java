package org.example.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record PayRequest(
            @NotNull Long orderId,
            @NotBlank String scenario
    ) {
    }

    public record PaymentView(
            Long orderId,
            String paymentNo,
            BigDecimal amount,
            String status,
            String scenario
    ) {
    }
}
