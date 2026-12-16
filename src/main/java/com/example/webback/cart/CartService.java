package com.example.webback.cart;

import com.example.webback.cart.dto.AddToCartRequest;
import com.example.webback.cart.dto.CartItemResponse;
import com.example.webback.cart.dto.CartResponse;
import com.example.webback.common.exception.BadRequestException;
import com.example.webback.common.exception.ResourceNotFoundException;
import com.example.webback.product.Product;
import com.example.webback.product.ProductRepository;
import com.example.webback.shop.ShopStatus;
import com.example.webback.user.User;
import com.example.webback.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {
        List<CartItemResponse> items = cartItemRepository.findAllByUserIdOrderByIdDesc(userId)
                .stream()
                .map(CartItemResponse::from)
                .toList();
        return CartResponse.of(items);
    }

    @Transactional
    public CartResponse addToCart(Long userId, AddToCartRequest request) {
        Product product = productRepository.findPublicById(request.getProductId(), ShopStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tồn tại hoặc đã ngừng bán"));

        if (product.getShop().getUser().getId().equals(userId)) {
            throw new BadRequestException("Không thể thêm sản phẩm của chính cửa hàng bạn vào giỏ hàng");
        }

        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, product.getId())
                .orElse(null);

        int newQuantity = request.getQuantity() + (item != null ? item.getQuantity() : 0);
        validateStock(product, newQuantity);

        if (item == null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
            item = CartItem.builder()
                    .user(user)
                    .product(product)
                    .quantity(newQuantity)
                    .build();
        } else {
            item.setQuantity(newQuantity);
        }

        cartItemRepository.save(item);
        return getCart(userId);
    }

    @Transactional
    public CartResponse updateQuantity(Long userId, Long productId, Integer quantity) {
        CartItem item = getCartItemOrThrow(userId, productId);
        Product product = item.getProduct();
        validateProductAvailable(product);
        validateStock(product, quantity);

        item.setQuantity(quantity);
        cartItemRepository.save(item);
        return getCart(userId);
    }

    @Transactional
    public CartResponse changeQuantity(Long userId, Long productId, int delta) {
        CartItem item = getCartItemOrThrow(userId, productId);
        int newQuantity = item.getQuantity() + delta;

        if (newQuantity <= 0) {
            cartItemRepository.delete(item);
            return getCart(userId);
        }

        if (delta > 0) {
            Product product = item.getProduct();
            validateProductAvailable(product);
            validateStock(product, newQuantity);
        }

        item.setQuantity(newQuantity);
        cartItemRepository.save(item);
        return getCart(userId);
    }

    @Transactional
    public CartResponse removeItem(Long userId, Long productId) {
        CartItem item = getCartItemOrThrow(userId, productId);
        cartItemRepository.delete(item);
        return getCart(userId);
    }

    @Transactional
    public void clearCart(Long userId) {
        cartItemRepository.deleteAllByUserId(userId);
    }

    private CartItem getCartItemOrThrow(Long userId, Long productId) {
        return cartItemRepository.findByUserIdAndProductId(userId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không có trong giỏ hàng"));
    }

    private void validateProductAvailable(Product product) {
        if (!Boolean.TRUE.equals(product.getIsActive()) || product.getShop().getIsApproved() != ShopStatus.ACTIVE) {
            throw new BadRequestException("Sản phẩm đã ngừng bán hoặc cửa hàng không còn hoạt động");
        }
    }

    private void validateStock(Product product, int requestedQuantity) {
        if (product.getStockQuantity() <= 0) {
            throw new BadRequestException("Sản phẩm đã hết hàng");
        }
        if (requestedQuantity > product.getStockQuantity()) {
            throw new BadRequestException("Số lượng trong kho không đủ (còn lại: " + product.getStockQuantity() + ")");
        }
    }
}
