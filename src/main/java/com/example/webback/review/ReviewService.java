package com.example.webback.review;

import com.example.webback.common.exception.BadRequestException;
import com.example.webback.common.exception.ResourceNotFoundException;
import com.example.webback.order.Order;
import com.example.webback.order.OrderRepository;
import com.example.webback.order.OrderStatus;
import com.example.webback.product.Product;
import com.example.webback.product.ProductRepository;
import com.example.webback.review.dto.CreateOrUpdateReviewRequest;
import com.example.webback.review.dto.ProductReviewsResponse;
import com.example.webback.review.dto.ReviewResponse;
import com.example.webback.shop.ShopStatus;
import com.example.webback.user.User;
import com.example.webback.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Transactional
    public ReviewResponse submitReview(Long userId, CreateOrUpdateReviewRequest request) {
        Order order = orderRepository.findByIdAndUserId(request.getOrderId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));

        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new BadRequestException("Chỉ có thể đánh giá sản phẩm khi đơn hàng đã hoàn thành");
        }

        boolean productInOrder = order.getItems().stream()
                .anyMatch(item -> item.getProduct().getId().equals(request.getProductId()));
        if (!productInOrder) {
            throw new BadRequestException("Sản phẩm không thuộc đơn hàng này");
        }

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm"));

        Review review = reviewRepository
                .findByUserIdAndProductIdAndOrderId(userId, request.getProductId(), request.getOrderId())
                .orElse(null);

        String normalizedComment = request.getComment() != null && !request.getComment().isBlank()
                ? request.getComment().trim()
                : null;

        if (review == null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
            review = Review.builder()
                    .user(user)
                    .product(product)
                    .order(order)
                    .rating(request.getRating())
                    .comment(normalizedComment)
                    .build();
        } else {
            review.setRating(request.getRating());
            if (request.getComment() != null) {
                review.setComment(normalizedComment);
            }
        }

        Review saved = reviewRepository.save(review);
        reviewRepository.flush();
        refreshProductRatingStats(product);

        return ReviewResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ProductReviewsResponse getPublicProductReviews(Long productId, Integer rating, int page, int size) {
        if (rating != null && (rating < 1 || rating > 5)) {
            throw new BadRequestException("Số sao lọc phải từ 1 đến 5");
        }
        Product product = productRepository.findPublicById(productId, ShopStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm"));

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize);

        Page<ReviewResponse> reviews = reviewRepository
                .findPublicReviewsByProduct(productId, rating, pageable)
                .map(ReviewResponse::from);

        return ProductReviewsResponse.builder()
                .productId(product.getId())
                .avgRating(product.getAvgRating())
                .reviewCount(product.getReviewCount())
                .reviews(reviews)
                .build();
    }

    @Transactional
    public void deleteReviewByAdmin(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đánh giá"));
        Product product = review.getProduct();
        reviewRepository.delete(review);
        reviewRepository.flush();
        refreshProductRatingStats(product);
    }

    private void refreshProductRatingStats(Product product) {
        long count = reviewRepository.countByProductId(product.getId());
        Double avg = reviewRepository.findAverageRatingByProductId(product.getId());
        BigDecimal roundedAvg = avg == null
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP);
        product.setReviewCount((int) count);
        product.setAvgRating(roundedAvg);
        productRepository.save(product);
    }
}
