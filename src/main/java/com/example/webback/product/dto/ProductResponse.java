package com.example.webback.product.dto;

import com.example.webback.product.Product;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class ProductResponse {
    private Long id;
    private Long shopId;
    private String shopName;
    private Long categoryId;
    private String categoryName;
    private String name;
    private String description;
    private BigDecimal price;
    private Integer stockQuantity;
    private Integer soldQuantity;
    private Boolean isActive;
    private BigDecimal avgRating;
    private Integer reviewCount;
    private LocalDateTime createdAt;
    private List<ProductImageResponse> images;

    public static ProductResponse from(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .shopId(product.getShop().getId())
                .shopName(product.getShop().getShopName())
                .categoryId(product.getCategory() != null ? product.getCategory().getId() : null)
                .categoryName(product.getCategory() != null ? product.getCategory().getName() : null)
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stockQuantity(product.getStockQuantity())
                .soldQuantity(product.getSoldQuantity())
                .isActive(product.getIsActive())
                .avgRating(product.getAvgRating())
                .reviewCount(product.getReviewCount())
                .createdAt(product.getCreatedAt())
                .images(product.getImages().stream().map(ProductImageResponse::from).toList())
                .build();
    }
}
