package com.example.webback.order.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class PlaceOrderResponse {
    private List<OrderResponse> orders;
    private int totalOrders;
    private BigDecimal grandTotalAmount;
}
