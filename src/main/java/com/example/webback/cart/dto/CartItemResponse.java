package com.example.webback.cart.dto;

import com.example.webback.cart.CartItem;
import com.example.webback.product.Product;
import com.example.webback.product.ProductImage;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class CartItemResponse {
    private Long id;
    private Long productId;
    private String productName;
    private String productImageUrl;
    private BigDecimal price;
    private Integer stockQuantity;
    private Boolean productActive;
    private Long shopId;
    private String shopName;
    private Integer quantity;
    private BigDecimal subtotal;

    public static CartItemResponse from(CartItem item) {
        Product product = item.getProduct();
        String imageUrl = product.getImages().stream()
                .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                .map(ProductImage::getImageUrl)
                .findFirst()
                .orElseGet(() -> product.getImages().stream()
                        .map(ProductImage::getImageUrl)
                        .findFirst()
                        .orElse(null));

        BigDecimal subtotal = product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));

        return CartItemResponse.builder()
                .id(item.getId())
                .productId(product.getId())
                .productName(product.getName())
                .productImageUrl(imageUrl)
                .price(product.getPrice())
                .stockQuantity(product.getStockQuantity())
                .productActive(product.getIsActive())
                .shopId(product.getShop().getId())
                .shopName(product.getShop().getShopName())
                .quantity(item.getQuantity())
                .subtotal(subtotal)
                .build();
    }
}
