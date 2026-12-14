package com.example.webback.review.dto;

import lombok.Builder;
import lombok.Getter;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;

@Getter
@Builder
public class ProductReviewsResponse {
    private Long productId;
    private BigDecimal avgRating;
    private Integer reviewCount;
    private Page<ReviewResponse> reviews;
}
