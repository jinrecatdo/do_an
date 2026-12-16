package com.example.webback.shop;

import com.example.webback.common.ApiResponse;
import com.example.webback.shop.dto.ShopResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/shops")
@RequiredArgsConstructor
public class AdminShopController {

    private final ShopService shopService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ShopResponse>>> getShops(
            @RequestParam(required = false) ShopStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<ShopResponse> shops = shopService.getShopsForAdmin(status, keyword, page, size);
        return ResponseEntity.ok(ApiResponse.ok(shops));
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<ShopResponse>> approveShop(@PathVariable Long id) {
        ShopResponse updated = shopService.approveShop(id);
        return ResponseEntity.ok(ApiResponse.ok("Đã duyệt cửa hàng và nâng cấp tài khoản lên người bán", updated));
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<ShopResponse>> rejectShop(@PathVariable Long id) {
        ShopResponse updated = shopService.rejectShop(id);
        return ResponseEntity.ok(ApiResponse.ok("Đã từ chối cửa hàng", updated));
    }

    @PatchMapping("/{id}/ban")
    public ResponseEntity<ApiResponse<ShopResponse>> banShop(@PathVariable Long id) {
        ShopResponse updated = shopService.banShop(id);
        return ResponseEntity.ok(ApiResponse.ok("Đã khóa cửa hàng", updated));
    }
}
