package com.example.webback.shop;

import com.example.webback.common.ApiResponse;
import com.example.webback.security.CustomUserDetails;
import com.example.webback.shop.dto.RegisterShopRequest;
import com.example.webback.shop.dto.ShopResponse;
import com.example.webback.shop.dto.UpdateShopRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/shops")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;

    @PostMapping
    public ResponseEntity<ApiResponse<ShopResponse>> registerShop(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody RegisterShopRequest request
    ) {
        ShopResponse shop = shopService.registerShop(userDetails.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Đăng ký cửa hàng thành công, đang chờ duyệt", shop));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<ShopResponse>> getMyShop(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.ok(shopService.getMyShop(userDetails.getId())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ShopResponse>> getShopById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shopService.getPublicShopById(id)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ShopResponse>>> getActiveShops(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(shopService.getActiveShops(keyword, page, size)));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<ShopResponse>> updateMyShop(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateShopRequest request
    ) {
        ShopResponse updated = shopService.updateMyShop(userDetails.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật thông tin cửa hàng thành công", updated));
    }

    @PutMapping(value = "/me/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ShopResponse>> updateMyShopLogo(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam("file") MultipartFile file
    ) {
        ShopResponse updated = shopService.updateMyShopLogo(userDetails.getId(), file);
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật ảnh cửa hàng thành công", updated));
    }
}
