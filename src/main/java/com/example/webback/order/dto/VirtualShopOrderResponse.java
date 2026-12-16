package com.example.webback.order.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class VirtualShopOrderResponse {
    private Long shopId;
    private String shopName;
    private String shopAddress;
    private int totalQuantity;
    private BigDecimal shopTotalAmount;
    private List<OrderItemDetailResponse> items;
}
