package com.example.webback.category;

import com.example.webback.category.dto.CategoryResponse;
import com.example.webback.category.dto.CreateCategoryRequest;
import com.example.webback.category.dto.UpdateCategoryOrderRequest;
import com.example.webback.category.dto.UpdateCategoryRequest;
import com.example.webback.category.dto.UpdateCategoryStatusRequest;
import com.example.webback.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getCategories(
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(required = false) String keyword
    ) {
        return ResponseEntity.ok(ApiResponse.ok(categoryService.getCategoriesForAdmin(isActive, keyword)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(
            @Valid @RequestBody CreateCategoryRequest request
    ) {
        CategoryResponse created = categoryService.createCategory(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Thêm danh mục thành công", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCategoryRequest request
    ) {
        CategoryResponse updated = categoryService.updateCategory(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật danh mục thành công", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return ResponseEntity.ok(ApiResponse.okMessage("Xóa danh mục thành công"));
    }

    @PutMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategoryImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file
    ) {
        CategoryResponse updated = categoryService.updateCategoryImage(id, file);
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật ảnh danh mục thành công", updated));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategoryStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCategoryStatusRequest request
    ) {
        CategoryResponse updated = categoryService.updateCategoryStatus(id, request.getIsActive());
        String message = Boolean.TRUE.equals(request.getIsActive())
                ? "Đã kích hoạt danh mục"
                : "Đã ẩn danh mục";
        return ResponseEntity.ok(ApiResponse.ok(message, updated));
    }

    @PatchMapping("/{id}/order")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategoryOrder(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCategoryOrderRequest request
    ) {
        CategoryResponse updated = categoryService.updateCategoryOrder(id, request.getSortOrder());
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật thứ tự danh mục thành công", updated));
    }
}
