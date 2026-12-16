package com.example.webback.order.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class OrderPreviewResponse {
    private List<VirtualShopOrderResponse> shopOrders;
    private int totalOrders;
    private int totalItems;
    private int totalQuantity;
    private BigDecimal grandTotalAmount;
}
