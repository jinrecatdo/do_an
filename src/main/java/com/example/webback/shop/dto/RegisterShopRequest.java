package com.example.webback.shop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterShopRequest {

    @NotBlank(message = "Tên cửa hàng không được để trống")
    @Size(max = 150, message = "Tên cửa hàng tối đa 150 ký tự")
    private String shopName;

    private String description;

    @Size(max = 500, message = "URL ảnh cửa hàng tối đa 500 ký tự")
    private String logoUrl;

    @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
    private String address;

    @Size(max = 15, message = "Số điện thoại tối đa 15 ký tự")
    private String phone;
}
