package org.example.user;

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
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public ApiResponse<UserDtos.ProfileView> profile(@RequestHeader("Authorization") String authorization) {
        return ApiResponse.success(userService.profile(authorization));
    }

    @PutMapping("/profile")
    public ApiResponse<UserDtos.ProfileView> updateProfile(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody UserDtos.UpdateProfileRequest request
    ) {
        return ApiResponse.success(userService.updateProfile(authorization, request));
    }

    @GetMapping("/addresses")
    public ApiResponse<List<UserDtos.AddressView>> addresses(@RequestHeader("Authorization") String authorization) {
        return ApiResponse.success(userService.addresses(authorization));
    }

    @PostMapping("/addresses")
    public ApiResponse<UserDtos.AddressView> createAddress(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody UserDtos.AddressRequest request
    ) {
        return ApiResponse.success(userService.createAddress(authorization, request));
    }

    @PutMapping("/addresses/{addressId}")
    public ApiResponse<UserDtos.AddressView> updateAddress(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long addressId,
            @Valid @RequestBody UserDtos.AddressRequest request
    ) {
        return ApiResponse.success(userService.updateAddress(authorization, addressId, request));
    }

    @DeleteMapping("/addresses/{addressId}")
    public ApiResponse<Void> deleteAddress(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long addressId
    ) {
        userService.deleteAddress(authorization, addressId);
        return ApiResponse.successMessage("Address deleted");
    }
}
