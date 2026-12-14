package com.example.webback.cart;

import com.example.webback.cart.dto.AddToCartRequest;
import com.example.webback.cart.dto.CartResponse;
import com.example.webback.cart.dto.UpdateCartItemRequest;
import com.example.webback.common.ApiResponse;
import com.example.webback.common.exception.BadRequestException;
import com.example.webback.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> getCart(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.ok(cartService.getCart(userDetails.getId())));
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartResponse>> addToCart(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody AddToCartRequest request
    ) {
        CartResponse cart = cartService.addToCart(userDetails.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Đã thêm sản phẩm vào giỏ hàng", cart));
    }

    @PutMapping("/items/{productId}")
    public ResponseEntity<ApiResponse<CartResponse>> updateQuantity(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long productId,
            @Valid @RequestBody UpdateCartItemRequest request
    ) {
        CartResponse cart = cartService.updateQuantity(userDetails.getId(), productId, request.getQuantity());
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật số lượng thành công", cart));
    }

    @PatchMapping("/items/{productId}/increase")
    public ResponseEntity<ApiResponse<CartResponse>> increaseQuantity(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") int amount
    ) {
        if (amount < 1) {
            throw new BadRequestException("Số lượng tăng phải lớn hơn hoặc bằng 1");
        }
        CartResponse cart = cartService.changeQuantity(userDetails.getId(), productId, amount);
        return ResponseEntity.ok(ApiResponse.ok("Đã tăng số lượng sản phẩm", cart));
    }

    @PatchMapping("/items/{productId}/decrease")
    public ResponseEntity<ApiResponse<CartResponse>> decreaseQuantity(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") int amount
    ) {
        if (amount < 1) {
            throw new BadRequestException("Số lượng giảm phải lớn hơn hoặc bằng 1");
        }
        CartResponse cart = cartService.changeQuantity(userDetails.getId(), productId, -amount);
        return ResponseEntity.ok(ApiResponse.ok("Đã giảm số lượng sản phẩm", cart));
    }

    @DeleteMapping("/items/{productId}")
    public ResponseEntity<ApiResponse<CartResponse>> removeItem(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long productId
    ) {
        CartResponse cart = cartService.removeItem(userDetails.getId(), productId);
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa sản phẩm khỏi giỏ hàng", cart));
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> clearCart(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        cartService.clearCart(userDetails.getId());
        return ResponseEntity.ok(ApiResponse.okMessage("Đã xóa toàn bộ giỏ hàng"));
    }
}
