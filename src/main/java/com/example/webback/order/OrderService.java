package com.example.webback.order;

import com.example.webback.cart.CartItem;
import com.example.webback.cart.CartItemRepository;
import com.example.webback.common.exception.BadRequestException;
import com.example.webback.common.exception.ResourceNotFoundException;
import com.example.webback.order.dto.*;
import com.example.webback.product.Product;
import com.example.webback.product.ProductImage;
import com.example.webback.product.ProductRepository;
import com.example.webback.shop.Shop;
import com.example.webback.shop.ShopRepository;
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
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final DateTimeFormatter CODE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyMMddHHmmss");

    private final OrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional(readOnly = true)
    public OrderPreviewResponse previewOrders(Long userId, List<Long> productIds) {
        List<CartItem> selectedItems = loadAndValidateSelectedCartItems(userId, productIds);
        Map<Shop, List<CartItem>> groupedByShop = groupByShop(selectedItems);

        List<VirtualShopOrderResponse> shopOrders = new ArrayList<>();
        BigDecimal grandTotal = BigDecimal.ZERO;
        int totalQuantity = 0;

        for (Map.Entry<Shop, List<CartItem>> entry : groupedByShop.entrySet()) {
            Shop shop = entry.getKey();
            List<CartItem> items = entry.getValue();

            List<OrderItemDetailResponse> itemDetails = new ArrayList<>();
            BigDecimal shopTotal = BigDecimal.ZERO;
            int shopQuantity = 0;

            for (CartItem cartItem : items) {
                Product product = cartItem.getProduct();
                BigDecimal subtotal = product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
                shopTotal = shopTotal.add(subtotal);
                shopQuantity += cartItem.getQuantity();

                itemDetails.add(OrderItemDetailResponse.builder()
                        .productId(product.getId())
                        .productName(product.getName())
                        .productImageUrl(resolvePrimaryImageUrl(product))
                        .price(product.getPrice())
                        .quantity(cartItem.getQuantity())
                        .subtotal(subtotal)
                        .build());
            }

            grandTotal = grandTotal.add(shopTotal);
            totalQuantity += shopQuantity;

            shopOrders.add(VirtualShopOrderResponse.builder()
                    .shopId(shop.getId())
                    .shopName(shop.getShopName())
                    .shopAddress(shop.getAddress())
                    .totalQuantity(shopQuantity)
                    .shopTotalAmount(shopTotal)
                    .items(itemDetails)
                    .build());
        }

        return OrderPreviewResponse.builder()
                .shopOrders(shopOrders)
                .totalOrders(shopOrders.size())
                .totalItems(selectedItems.size())
                .totalQuantity(totalQuantity)
                .grandTotalAmount(grandTotal)
                .build();
    }

    @Transactional
    public PlaceOrderResponse placeOrders(Long userId, PlaceOrderRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));

        List<CartItem> selectedItems = loadAndValidateSelectedCartItems(userId, request.getProductIds());
        Map<Shop, List<CartItem>> groupedByShop = groupByShop(selectedItems);

        PaymentMethod paymentMethod = request.getPaymentMethod() != null
                ? request.getPaymentMethod()
                : PaymentMethod.COD;

        List<OrderResponse> createdOrders = new ArrayList<>();
        BigDecimal grandTotal = BigDecimal.ZERO;

        for (Map.Entry<Shop, List<CartItem>> entry : groupedByShop.entrySet()) {
            List<CartItem> shopItems = entry.getValue();

            Order order = Order.builder()
                    .user(user)
                    .orderCode(generateOrderCode())
                    .totalAmount(BigDecimal.ZERO)
                    .shippingAddress(request.getShippingAddress().trim())
                    .receiverName(request.getReceiverName().trim())
                    .phone(request.getPhone().trim())
                    .status(OrderStatus.PENDING)
                    .paymentMethod(paymentMethod)
                    .note(request.getNote())
                    .build();

            BigDecimal shopTotal = BigDecimal.ZERO;
            for (CartItem cartItem : shopItems) {
                Product product = cartItem.getProduct();
                int qty = cartItem.getQuantity();

                // Trừ tồn kho và tăng lượt bán
                product.setStockQuantity(product.getStockQuantity() - qty);
                product.setSoldQuantity(product.getSoldQuantity() + qty);
                productRepository.save(product);

                BigDecimal subtotal = product.getPrice().multiply(BigDecimal.valueOf(qty));
                shopTotal = shopTotal.add(subtotal);

                order.getItems().add(OrderItem.builder()
                        .order(order)
                        .product(product)
                        .shop(product.getShop())
                        .shopName(product.getShop().getShopName())
                        .productName(product.getName())
                        .productImage(resolvePrimaryImageUrl(product))
                        .price(product.getPrice())
                        .quantity(qty)
                        .subtotal(subtotal)
                        .build());
            }

            order.setTotalAmount(shopTotal);
            Order savedOrder = orderRepository.save(order);
            createdOrders.add(OrderResponse.from(savedOrder));
            grandTotal = grandTotal.add(shopTotal);
        }

        // Xóa các sản phẩm đã đặt khỏi giỏ hàng
        cartItemRepository.deleteAll(selectedItems);

        return PlaceOrderResponse.builder()
                .orders(createdOrders)
                .totalOrders(createdOrders.size())
                .grandTotalAmount(grandTotal)
                .build();
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getMyOrders(Long userId, OrderStatus status, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize);
        return orderRepository.findMyOrders(userId, status, pageable)
                .map(OrderResponse::from);
    }

    @Transactional(readOnly = true)
    public OrderResponse getMyOrderDetail(Long userId, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancelOrderByUser(Long userId, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        return cancelOrderInternal(order);
    }

    @Transactional
    public OrderResponse completeOrderByUser(Long userId, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        if (order.getStatus() != OrderStatus.SHIPPING) {
            throw new BadRequestException("Chỉ có thể hoàn thành đơn hàng đang ở trạng thái SHIPPING");
        }
        order.setStatus(OrderStatus.COMPLETED);
        order.setCompletedAt(LocalDateTime.now());
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getSellerOrders(Long userId, OrderStatus status, String orderCode, int page, int size) {
        Shop shop = getActiveSellerShop(userId);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize);
        String normalizedOrderCode = orderCode == null ? null : orderCode.trim();
        return orderRepository.findSellerOrders(shop.getId(), status, normalizedOrderCode, pageable)
                .map(OrderResponse::from);
    }

    @Transactional(readOnly = true)
    public OrderResponse getSellerOrderDetail(Long userId, Long orderId) {
        Order order = getSellerOwnedOrder(userId, orderId);
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse confirmOrder(Long userId, Long orderId) {
        Order order = getSellerOwnedOrder(userId, orderId);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BadRequestException("Chỉ có thể xác nhận đơn hàng đang ở trạng thái PENDING");
        }
        order.setStatus(OrderStatus.CONFIRMED);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse shipOrder(Long userId, Long orderId) {
        Order order = getSellerOwnedOrder(userId, orderId);
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new BadRequestException("Chỉ có thể chuyển giao hàng khi đơn hàng đang ở trạng thái CONFIRMED");
        }
        order.setStatus(OrderStatus.SHIPPING);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse cancelOrderBySeller(Long userId, Long orderId) {
        Order order = getSellerOwnedOrder(userId, orderId);
        return cancelOrderInternal(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getOrdersForAdmin(OrderStatus status, Long shopId, Long userId, String orderCode, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize);
        String normalizedOrderCode = orderCode == null ? null : orderCode.trim();
        return orderRepository.findOrdersForAdmin(status, shopId, userId, normalizedOrderCode, pageable)
                .map(OrderResponse::from);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderDetailForAdmin(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancelOrderByAdmin(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        if (order.getStatus() == OrderStatus.COMPLETED) {
            throw new BadRequestException("Không thể hủy đơn hàng đã hoàn thành");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Đơn hàng đã bị hủy trước đó");
        }
        return restoreStockAndCancel(order);
    }

    private OrderResponse cancelOrderInternal(Order order) {
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new BadRequestException("Chỉ có thể hủy đơn hàng ở trạng thái PENDING hoặc CONFIRMED");
        }
        return restoreStockAndCancel(order);
    }

    private OrderResponse restoreStockAndCancel(Order order) {
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            int qty = item.getQuantity();
            product.setStockQuantity(product.getStockQuantity() + qty);
            product.setSoldQuantity(Math.max(0, product.getSoldQuantity() - qty));
            productRepository.save(product);
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());
        return OrderResponse.from(orderRepository.save(order));
    }

    private Shop getActiveSellerShop(Long userId) {
        Shop shop = shopRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa đăng ký cửa hàng"));
        if (shop.getIsApproved() != ShopStatus.ACTIVE) {
            throw new BadRequestException("Cửa hàng chưa được duyệt hoặc đang bị khóa");
        }
        return shop;
    }

    private Order getSellerOwnedOrder(Long userId, Long orderId) {
        Shop shop = getActiveSellerShop(userId);
        return orderRepository.findByIdAndShopId(orderId, shop.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng trong cửa hàng của bạn"));
    }

    private List<CartItem> loadAndValidateSelectedCartItems(Long userId, List<Long> productIds) {
        List<Long> distinctIds = productIds.stream().distinct().toList();
        List<CartItem> items = cartItemRepository.findAllByUserIdAndProductIdInOrderByIdDesc(userId, distinctIds);

        if (items.size() != distinctIds.size()) {
            throw new BadRequestException("Một số sản phẩm được chọn không có trong giỏ hàng của bạn");
        }

        for (CartItem item : items) {
            Product product = item.getProduct();
            if (!Boolean.TRUE.equals(product.getIsActive()) || product.getShop().getIsApproved() != ShopStatus.ACTIVE) {
                throw new BadRequestException("Sản phẩm \"" + product.getName() + "\" đã ngừng bán hoặc cửa hàng không hoạt động");
            }
            if (product.getStockQuantity() < item.getQuantity()) {
                throw new BadRequestException("Sản phẩm \"" + product.getName()
                        + "\" không đủ tồn kho (còn lại: " + product.getStockQuantity() + ")");
            }
        }
        return items;
    }

    private Map<Shop, List<CartItem>> groupByShop(List<CartItem> items) {
        Map<Shop, List<CartItem>> grouped = new LinkedHashMap<>();
        for (CartItem item : items) {
            Shop shop = item.getProduct().getShop();
            grouped.computeIfAbsent(shop, k -> new ArrayList<>()).add(item);
        }
        return grouped;
    }

    private String resolvePrimaryImageUrl(Product product) {
        return product.getImages().stream()
                .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                .map(ProductImage::getImageUrl)
                .findFirst()
                .orElseGet(() -> product.getImages().stream()
                        .map(ProductImage::getImageUrl)
                        .findFirst()
                        .orElse(null));
    }

    private String generateOrderCode() {
        String timePart = LocalDateTime.now().format(CODE_TIME_FORMAT);
        int randomPart = 1000 + secureRandom.nextInt(9000);
        return "ORD" + timePart + randomPart;
    }
}
