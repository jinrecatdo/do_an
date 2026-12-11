package com.example.webback.shop;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ShopRepository extends JpaRepository<Shop, Long> {
    Optional<Shop> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
    Optional<Shop> findByIdAndIsApproved(Long id, ShopStatus isApproved);

    @Query("""
            SELECT s FROM Shop s
            WHERE (:status IS NULL OR s.isApproved = :status)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(s.shopName) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Shop> searchByStatusAndKeyword(
            @Param("status") ShopStatus status,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
