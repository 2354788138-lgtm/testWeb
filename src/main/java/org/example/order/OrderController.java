package org.example.order;

import jakarta.validation.Valid;
import org.example.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/orders")
    public ApiResponse<OrderDtos.OrderView> createOrder(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody OrderDtos.CreateOrderRequest request
    ) {
        return ApiResponse.success(orderService.createOrder(authorization, request));
    }

    @GetMapping("/orders")
    public ApiResponse<List<OrderDtos.OrderView>> userOrders(@RequestHeader("Authorization") String authorization) {
        return ApiResponse.success(orderService.listUserOrders(authorization));
    }

    @GetMapping("/orders/{orderId}")
    public ApiResponse<OrderDtos.OrderView> userOrder(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long orderId
    ) {
        return ApiResponse.success(orderService.getUserOrder(authorization, orderId));
    }

    @PostMapping("/orders/{orderId}/cancel")
    public ApiResponse<Void> cancelOrder(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long orderId
    ) {
        orderService.cancelOrder(authorization, orderId);
        return ApiResponse.successMessage("Order cancelled");
    }

    @PostMapping("/orders/{orderId}/confirm-delivery")
    public ApiResponse<Void> confirmDelivery(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long orderId
    ) {
        orderService.markDelivered(authorization, orderId);
        return ApiResponse.successMessage("Order completed");
    }

    @GetMapping("/admin/orders")
    public ApiResponse<List<OrderDtos.OrderView>> allOrders(@RequestHeader("Authorization") String authorization) {
        return ApiResponse.success(orderService.listAllOrders(authorization));
    }

    @PostMapping("/admin/orders/{orderId}/ship")
    public ApiResponse<Void> shipOrder(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long orderId,
            @RequestParam(defaultValue = "SF-TEST-001") String trackingNo
    ) {
        orderService.shipOrder(authorization, orderId, trackingNo);
        return ApiResponse.successMessage("Order shipped");
    }
}
