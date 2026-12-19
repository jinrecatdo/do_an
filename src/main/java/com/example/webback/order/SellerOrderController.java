package com.example.webback.order;

import com.example.webback.common.ApiResponse;
import com.example.webback.order.dto.OrderResponse;
import com.example.webback.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seller/orders")
@RequiredArgsConstructor
public class SellerOrderController {

    private final OrderService orderService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getSellerOrders(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String orderCode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                orderService.getSellerOrders(userDetails.getId(), status, orderCode, page, size)
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> getSellerOrderDetail(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getSellerOrderDetail(userDetails.getId(), id)));
    }

    @PatchMapping("/{id}/confirm")
    public ResponseEntity<ApiResponse<OrderResponse>> confirmOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id
    ) {
        OrderResponse updated = orderService.confirmOrder(userDetails.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Đã xác nhận đơn hàng", updated));
    }

    @PatchMapping("/{id}/ship")
    public ResponseEntity<ApiResponse<OrderResponse>> shipOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id
    ) {
        OrderResponse updated = orderService.shipOrder(userDetails.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Đã chuyển đơn hàng sang trạng thái đang giao", updated));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id
    ) {
        OrderResponse updated = orderService.cancelOrderBySeller(userDetails.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Đã hủy đơn hàng", updated));
    }
}
