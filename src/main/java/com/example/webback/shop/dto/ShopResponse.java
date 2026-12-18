package com.example.webback.shop.dto;

import com.example.webback.product.dto.ProductResponse;
import com.example.webback.shop.Shop;
import com.example.webback.shop.ShopStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ShopResponse {
    private Long id;
    private Long userId;
    private String ownerUsername;
    private String shopName;
    private String description;
    private String logoUrl;
    private String address;
    private String phone;
    private ShopStatus isApproved;
    private LocalDateTime createdAt;
    private List<ProductResponse> products;

    public static ShopResponse from(Shop shop) {
        return from(shop, null);
    }

    public static ShopResponse from(Shop shop, List<ProductResponse> products) {
        return ShopResponse.builder()
                .id(shop.getId())
                .userId(shop.getUser().getId())
                .ownerUsername(shop.getUser().getUsername())
                .shopName(shop.getShopName())
                .description(shop.getDescription())
                .logoUrl(shop.getLogoUrl())
                .address(shop.getAddress())
                .phone(shop.getPhone())
                .isApproved(shop.getIsApproved())
                .createdAt(shop.getCreatedAt())
                .products(products)
                .build();
    }
}
