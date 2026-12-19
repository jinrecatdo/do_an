package com.example.webback.order.dto;

import com.example.webback.order.Order;
import com.example.webback.order.OrderItem;
import com.example.webback.order.OrderStatus;
import com.example.webback.order.PaymentMethod;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class OrderResponse {
    private Long id;
    private String orderCode;
    private Long shopId;
    private String shopName;
    private BigDecimal totalAmount;
    private String shippingAddress;
    private String receiverName;
    private String phone;
    private OrderStatus status;
    private PaymentMethod paymentMethod;
    private String note;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private LocalDateTime cancelledAt;
    private List<OrderItemDetailResponse> items;

    public static OrderResponse from(Order order) {
        List<OrderItem> orderItems = order.getItems();
        Long shopId = null;
        String shopName = null;
        if (!orderItems.isEmpty() && orderItems.get(0).getShop() != null) {
            shopId = orderItems.get(0).getShop().getId();
            shopName = orderItems.get(0).getShopName();
        }

        List<OrderItemDetailResponse> itemResponses = orderItems.stream()
                .map(item -> OrderItemDetailResponse.builder()
                        .productId(item.getProduct().getId())
                        .productName(item.getProductName())
                        .productImageUrl(item.getProductImage())
                        .price(item.getPrice())
                        .quantity(item.getQuantity())
                        .subtotal(item.getSubtotal())
                        .build())
                .toList();

        return OrderResponse.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .shopId(shopId)
                .shopName(shopName)
                .totalAmount(order.getTotalAmount())
                .shippingAddress(order.getShippingAddress())
                .receiverName(order.getReceiverName())
                .phone(order.getPhone())
                .status(order.getStatus())
                .paymentMethod(order.getPaymentMethod())
                .note(order.getNote())
                .createdAt(order.getCreatedAt())
                .completedAt(order.getCompletedAt())
                .cancelledAt(order.getCancelledAt())
                .items(itemResponses)
                .build();
    }
}
