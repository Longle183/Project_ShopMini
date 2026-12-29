package com.shopmini.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @NotBlank(message = "Tên người nhận không được để trống")
        @Size(max = 150, message = "Tên người nhận tối đa 150 ký tự")
        String recipientName,

        @NotBlank(message = "Số điện thoại không được để trống")
        @Size(max = 30, message = "Số điện thoại tối đa 30 ký tự")
        String phone,

        @NotBlank(message = "Địa chỉ đường phố không được để trống")
        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
        String street,

        @Size(max = 100, message = "Phường/Xã tối đa 100 ký tự")
        String ward,

        @Size(max = 100, message = "Quận/Huyện tối đa 100 ký tự")
        String district,

        @NotBlank(message = "Tỉnh/Thành phố không được để trống")
        @Size(max = 100, message = "Tỉnh/Thành phố tối đa 100 ký tự")
        String city,

        @JsonProperty("isDefault")
        boolean isDefault
) {
}
