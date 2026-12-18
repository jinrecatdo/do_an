package com.example.webback.product;

import com.example.webback.shop.ShopStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByIdAndShopId(Long id, Long shopId);
    List<Product> findAllByShopIdAndIsActiveTrueOrderByCreatedAtDesc(Long shopId);

    @Modifying
    @Query("UPDATE Product p SET p.isActive = false WHERE p.shop.id = :shopId AND p.isActive = true")
    int deactivateAllByShopId(@Param("shopId") Long shopId);

    @Query("""
            SELECT p FROM Product p
            WHERE p.shop.id = :shopId
              AND (:isActive IS NULL OR p.isActive = :isActive)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Product> searchByShop(
            @Param("shopId") Long shopId,
            @Param("isActive") Boolean isActive,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    @Query("""
            SELECT p FROM Product p
            WHERE (:isActive IS NULL OR p.isActive = :isActive)
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
              AND (:shopId IS NULL OR p.shop.id = :shopId)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Product> searchForAdmin(
            @Param("isActive") Boolean isActive,
            @Param("categoryId") Long categoryId,
            @Param("shopId") Long shopId,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    @Query("""
            SELECT p FROM Product p
            WHERE p.isActive = true
              AND p.shop.isApproved = :shopStatus
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:minRating IS NULL OR p.avgRating >= :minRating)
            """)
    Page<Product> searchPublicProducts(
            @Param("shopStatus") ShopStatus shopStatus,
            @Param("categoryId") Long categoryId,
            @Param("keyword") String keyword,
            @Param("minRating") BigDecimal minRating,
            Pageable pageable
    );

    @Query("""
            SELECT p FROM Product p
            WHERE p.id = :id
              AND p.isActive = true
              AND p.shop.isApproved = :shopStatus
            """)
    Optional<Product> findPublicById(
            @Param("id") Long id,
            @Param("shopStatus") ShopStatus shopStatus
    );
}
