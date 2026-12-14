package com.example.webback.order.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class OrderPreviewRequest {

    @NotEmpty(message = "Vui lòng chọn ít nhất 1 sản phẩm trong giỏ hàng")
    private List<Long> productIds;
}
