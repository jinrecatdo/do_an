package com.example.webback.product;

import com.example.webback.common.ApiResponse;
import com.example.webback.product.dto.CreateProductRequest;
import com.example.webback.product.dto.ProductResponse;
import com.example.webback.product.dto.UpdateProductRequest;
import com.example.webback.product.dto.UpdateProductStatusRequest;
import com.example.webback.product.dto.UpdateProductStockRequest;
import com.example.webback.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/seller/products")
@RequiredArgsConstructor
public class SellerProductController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> getMyProducts(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                productService.getMyProducts(userDetails.getId(), isActive, keyword, page, size)
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> getMyProductDetail(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                productService.getProductDetailForSeller(userDetails.getId(), id)
        ));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute CreateProductRequest request,
            @RequestParam("primaryImage") MultipartFile primaryImage,
            @RequestParam(value = "secondaryImages", required = false) List<MultipartFile> secondaryImages
    ) {
        ProductResponse created = productService.createProduct(
                userDetails.getId(), request, primaryImage, secondaryImages
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Thêm sản phẩm thành công", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        ProductResponse updated = productService.updateProduct(userDetails.getId(), id, request);
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật sản phẩm thành công", updated));
    }

    @PutMapping(value = "/{id}/images/{sortOrder}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> updateImageByOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id,
            @PathVariable int sortOrder,
            @RequestParam("file") MultipartFile file
    ) {
        ProductResponse updated = productService.updateImageByOrder(userDetails.getId(), id, sortOrder, file);
        String message = sortOrder == 0
                ? "Cập nhật ảnh chính (thứ tự 0) thành công"
                : "Cập nhật ảnh phụ thứ tự " + sortOrder + " thành công";
        return ResponseEntity.ok(ApiResponse.ok(message, updated));
    }

    @PutMapping(value = "/{id}/images/secondary", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> updateSecondaryImages(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id,
            @RequestParam("files") List<MultipartFile> files
    ) {
        ProductResponse updated = productService.updateSecondaryImages(userDetails.getId(), id, files);
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật danh sách ảnh phụ thành công", updated));
    }

    @DeleteMapping("/{id}/images/{sortOrder}")
    public ResponseEntity<ApiResponse<ProductResponse>> deleteSecondaryImage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id,
            @PathVariable int sortOrder
    ) {
        ProductResponse updated = productService.deleteSecondaryImage(userDetails.getId(), id, sortOrder);
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa ảnh phụ thứ tự " + sortOrder, updated));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProductStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductStatusRequest request
    ) {
        ProductResponse updated = productService.updateProductStatus(userDetails.getId(), id, request.getIsActive());
        String message = Boolean.TRUE.equals(request.getIsActive())
                ? "Đã hiển thị sản phẩm"
                : "Đã ẩn sản phẩm";
        return ResponseEntity.ok(ApiResponse.ok(message, updated));
    }

    @PatchMapping("/{id}/stock")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProductStock(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductStockRequest request
    ) {
        ProductResponse updated = productService.updateProductStock(userDetails.getId(), id, request.getStockQuantity());
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật số lượng tồn kho thành công", updated));
    }
}
