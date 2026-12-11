package com.example.webback.category.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateCategoryStatusRequest {

    @NotNull(message = "Trạng thái danh mục không được để trống")
    private Boolean isActive;
}
