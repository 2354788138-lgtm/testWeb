package org.example.cart;

import jakarta.validation.Valid;
import org.example.common.ApiResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ApiResponse<List<CartDtos.CartItemView>> list(@RequestHeader("Authorization") String authorization) {
        return ApiResponse.success(cartService.list(authorization));
    }

    @PostMapping("/items")
    public ApiResponse<Void> add(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody CartDtos.AddCartItemRequest request
    ) {
        cartService.add(authorization, request);
        return ApiResponse.successMessage("Added to cart");
    }

    @PutMapping("/items/{cartItemId}")
    public ApiResponse<Void> update(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long cartItemId,
            @Valid @RequestBody CartDtos.UpdateCartItemRequest request
    ) {
        cartService.update(authorization, cartItemId, request);
        return ApiResponse.successMessage("Cart item updated");
    }

    @DeleteMapping("/items/{cartItemId}")
    public ApiResponse<Void> delete(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long cartItemId
    ) {
        cartService.delete(authorization, cartItemId);
        return ApiResponse.successMessage("Cart item deleted");
    }
}
