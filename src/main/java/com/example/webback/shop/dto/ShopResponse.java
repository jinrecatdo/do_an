package com.example.webback.shop.dto;

import com.example.webback.shop.Shop;
import com.example.webback.shop.ShopStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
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

    public static ShopResponse from(Shop shop) {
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
                .build();
    }
}
