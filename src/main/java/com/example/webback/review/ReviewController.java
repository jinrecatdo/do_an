package com.example.webback.review;

import com.example.webback.common.ApiResponse;
import com.example.webback.review.dto.CreateOrUpdateReviewRequest;
import com.example.webback.review.dto.ProductReviewsResponse;
import com.example.webback.review.dto.ReviewResponse;
import com.example.webback.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/api/reviews")
    public ResponseEntity<ApiResponse<ReviewResponse>> submitReview(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateOrUpdateReviewRequest request
    ) {
        ReviewResponse review = reviewService.submitReview(userDetails.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Đánh giá sản phẩm thành công", review));
    }

    @GetMapping("/api/products/{productId}/reviews")
    public ResponseEntity<ApiResponse<ProductReviewsResponse>> getPublicProductReviews(
            @PathVariable Long productId,
            @RequestParam(required = false) Integer rating,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.getPublicProductReviews(productId, rating, page, size)));
    }
}
