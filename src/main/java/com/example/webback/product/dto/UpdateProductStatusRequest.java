package com.example.webback.product.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateProductStatusRequest {

    @NotNull(message = "Trạng thái sản phẩm không được để trống")
    private Boolean isActive;
}
