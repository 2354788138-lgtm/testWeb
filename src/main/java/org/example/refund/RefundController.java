package org.example.refund;

import jakarta.validation.Valid;
import org.example.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class RefundController {

    private final RefundService refundService;

    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @PostMapping("/refunds")
    public ApiResponse<RefundDtos.RefundView> apply(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody RefundDtos.RefundRequest request
    ) {
        return ApiResponse.success(refundService.apply(authorization, request));
    }

    @GetMapping("/refunds")
    public ApiResponse<List<RefundDtos.RefundView>> refunds(@RequestHeader("Authorization") String authorization) {
        return ApiResponse.success(refundService.list(authorization));
    }

    @PostMapping("/admin/refunds/{refundId}/approve")
    public ApiResponse<Void> approve(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long refundId
    ) {
        refundService.approve(authorization, refundId);
        return ApiResponse.successMessage("Refund approved");
    }
}
