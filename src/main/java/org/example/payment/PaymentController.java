package org.example.payment;

import jakarta.validation.Valid;
import org.example.common.ApiResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/payments/pay")
    public ApiResponse<PaymentDtos.PaymentView> pay(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody PaymentDtos.PayRequest request
    ) {
        return ApiResponse.success(paymentService.pay(authorization, request));
    }

    @PostMapping("/test-support/mock-payment-callback")
    public ApiResponse<PaymentDtos.PaymentView> mockPayment(
            @RequestParam Long orderId,
            @RequestParam(defaultValue = "SUCCESS") String scenario
    ) {
        return ApiResponse.success(paymentService.mockCallback(orderId, scenario));
    }
}
