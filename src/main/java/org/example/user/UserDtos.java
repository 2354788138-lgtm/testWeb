package org.example.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class UserDtos {

    private UserDtos() {
    }

    public record ProfileView(
            Long id,
            String username,
            String role,
            String phone,
            String status
    ) {
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(min = 11, max = 32) String phone
    ) {
    }

    public record AddressRequest(
            @NotBlank String receiverName,
            @NotBlank String receiverPhone,
            @NotBlank String province,
            @NotBlank String city,
            @NotBlank String detailAddress,
            boolean isDefault
    ) {
    }

    public record AddressView(
            Long id,
            String receiverName,
            String receiverPhone,
            String province,
            String city,
            String detailAddress,
            boolean isDefault
    ) {
    }
}
