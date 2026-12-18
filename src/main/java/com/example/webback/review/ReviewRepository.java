package com.example.webback.review;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    Optional<Review> findByUserIdAndProductIdAndOrderId(Long userId, Long productId, Long orderId);

    @Query("""
            SELECT r FROM Review r
            WHERE r.product.id = :productId
              AND (:rating IS NULL OR r.rating = :rating)
            ORDER BY r.createdAt DESC, r.id DESC
            """)
    Page<Review> findPublicReviewsByProduct(
            @Param("productId") Long productId,
            @Param("rating") Integer rating,
            Pageable pageable
    );

    long countByProductId(Long productId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.product.id = :productId")
    Double findAverageRatingByProductId(@Param("productId") Long productId);
}
