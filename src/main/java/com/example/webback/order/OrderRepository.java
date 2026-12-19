package com.example.webback.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("""
            SELECT o FROM Order o
            WHERE o.user.id = :userId
              AND (:status IS NULL OR o.status = :status)
            ORDER BY o.createdAt DESC
            """)
    Page<Order> findMyOrders(
            @Param("userId") Long userId,
            @Param("status") OrderStatus status,
            Pageable pageable
    );

    Optional<Order> findByIdAndUserId(Long id, Long userId);

    @Query("""
            SELECT DISTINCT o FROM Order o
            JOIN o.items i
            WHERE i.shop.id = :shopId
              AND (:status IS NULL OR o.status = :status)
              AND (:orderCode IS NULL OR :orderCode = ''
                   OR LOWER(o.orderCode) LIKE LOWER(CONCAT('%', :orderCode, '%')))
            ORDER BY o.createdAt DESC
            """)
    Page<Order> findSellerOrders(
            @Param("shopId") Long shopId,
            @Param("status") OrderStatus status,
            @Param("orderCode") String orderCode,
            Pageable pageable
    );

    @Query("""
            SELECT DISTINCT o FROM Order o
            JOIN o.items i
            WHERE o.id = :orderId
              AND i.shop.id = :shopId
            """)
    Optional<Order> findByIdAndShopId(
            @Param("orderId") Long orderId,
            @Param("shopId") Long shopId
    );

    @Query("""
            SELECT DISTINCT o FROM Order o
            JOIN o.items i
            WHERE (:status IS NULL OR o.status = :status)
              AND (:shopId IS NULL OR i.shop.id = :shopId)
              AND (:userId IS NULL OR o.user.id = :userId)
              AND (:orderCode IS NULL OR :orderCode = ''
                   OR LOWER(o.orderCode) LIKE LOWER(CONCAT('%', :orderCode, '%')))
            ORDER BY o.createdAt DESC
            """)
    Page<Order> findOrdersForAdmin(
            @Param("status") OrderStatus status,
            @Param("shopId") Long shopId,
            @Param("userId") Long userId,
            @Param("orderCode") String orderCode,
            Pageable pageable
    );
}
