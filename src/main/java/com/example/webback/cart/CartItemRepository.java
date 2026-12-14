package com.example.webback.cart;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findAllByUserIdOrderByIdDesc(Long userId);
    List<CartItem> findAllByUserIdAndProductIdInOrderByIdDesc(Long userId, List<Long> productIds);
    Optional<CartItem> findByUserIdAndProductId(Long userId, Long productId);
    void deleteAllByUserId(Long userId);
}
