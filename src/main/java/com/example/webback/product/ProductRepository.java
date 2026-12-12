package com.example.webback.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByIdAndShopId(Long id, Long shopId);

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
}
