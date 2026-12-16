package com.example.webback.order;

import com.example.webback.common.ApiResponse;
import com.example.webback.order.dto.OrderPreviewRequest;
import com.example.webback.order.dto.OrderPreviewResponse;
import com.example.webback.order.dto.OrderResponse;
import com.example.webback.order.dto.PlaceOrderRequest;
import com.example.webback.order.dto.PlaceOrderResponse;
import com.example.webback.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/preview")
    public ResponseEntity<ApiResponse<OrderPreviewResponse>> previewOrders(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody OrderPreviewRequest request
    ) {
        OrderPreviewResponse preview = orderService.previewOrders(userDetails.getId(), request.getProductIds());
        return ResponseEntity.ok(ApiResponse.ok("Tạo đơn xem trước thành công", preview));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PlaceOrderResponse>> placeOrders(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody PlaceOrderRequest request
    ) {
        PlaceOrderResponse result = orderService.placeOrders(userDetails.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Đặt hàng thành công", result));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getMyOrders(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getMyOrders(userDetails.getId(), status, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> getMyOrderDetail(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getMyOrderDetail(userDetails.getId(), id)));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelMyOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id
    ) {
        OrderResponse updated = orderService.cancelOrderByUser(userDetails.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Đã hủy đơn hàng", updated));
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<OrderResponse>> completeMyOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id
    ) {
        OrderResponse updated = orderService.completeOrderByUser(userDetails.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Đã xác nhận hoàn thành đơn hàng", updated));
    }
}
