package com.example.webback.shop;

import com.example.webback.common.exception.BadRequestException;
import com.example.webback.common.exception.DuplicateResourceException;
import com.example.webback.common.exception.ResourceNotFoundException;
import com.example.webback.common.service.CloudinaryService;
import com.example.webback.product.ProductRepository;
import com.example.webback.product.dto.ProductResponse;
import com.example.webback.shop.dto.RegisterShopRequest;
import com.example.webback.shop.dto.ShopResponse;
import com.example.webback.shop.dto.UpdateShopRequest;
import com.example.webback.user.User;
import com.example.webback.user.UserRepository;
import com.example.webback.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ShopService {

    private final ShopRepository shopRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CloudinaryService cloudinaryService;

    @Transactional
    public ShopResponse registerShop(Long userId, RegisterShopRequest request) {
        if (shopRepository.existsByUserId(userId)) {
            throw new DuplicateResourceException("Bạn đã đăng ký cửa hàng rồi");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));

        Shop shop = Shop.builder()
                .user(user)
                .shopName(request.getShopName().trim())
                .description(request.getDescription())
                .logoUrl(request.getLogoUrl())
                .address(request.getAddress())
                .phone(request.getPhone())
                .isApproved(ShopStatus.PENDING)
                .build();

        return ShopResponse.from(shopRepository.save(shop));
    }

    @Transactional(readOnly = true)
    public ShopResponse getMyShop(Long userId) {
        Shop shop = shopRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa có cửa hàng"));
        return ShopResponse.from(shop);
    }

    @Transactional(readOnly = true)
    public ShopResponse getPublicShopById(Long shopId) {
        Shop shop = shopRepository.findByIdAndIsApproved(shopId, ShopStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cửa hàng"));
        List<ProductResponse> activeProducts = productRepository
                .findAllByShopIdAndIsActiveTrueOrderByCreatedAtDesc(shop.getId())
                .stream()
                .map(ProductResponse::from)
                .toList();
        return ShopResponse.from(shop, activeProducts);
    }

    @Transactional
    public ShopResponse updateMyShop(Long userId, UpdateShopRequest request) {
        Shop shop = shopRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa có cửa hàng"));
        ensureNotBanned(shop);

        shop.setShopName(request.getShopName().trim());
        shop.setDescription(request.getDescription());
        if (request.getLogoUrl() != null) {
            shop.setLogoUrl(request.getLogoUrl());
        }
        shop.setAddress(request.getAddress());
        shop.setPhone(request.getPhone());

        return ShopResponse.from(shopRepository.save(shop));
    }

    @Transactional
    public ShopResponse updateMyShopLogo(Long userId, MultipartFile file) {
        Shop shop = shopRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa có cửa hàng"));
        ensureNotBanned(shop);

        String logoUrl = cloudinaryService.uploadImage(file, "shops");
        shop.setLogoUrl(logoUrl);
        return ShopResponse.from(shopRepository.save(shop));
    }

    @Transactional(readOnly = true)
    public Page<ShopResponse> getShopsForAdmin(ShopStatus status, String keyword, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        return shopRepository.searchByStatusAndKeyword(status, normalizedKeyword, pageable)
                .map(ShopResponse::from);
    }

    @Transactional
    public ShopResponse approveShop(Long shopId) {
        Shop shop = getShopOrThrow(shopId);
        if (shop.getIsApproved() == ShopStatus.ACTIVE) {
            throw new BadRequestException("Cửa hàng đã được duyệt trước đó");
        }
        shop.setIsApproved(ShopStatus.ACTIVE);

        User owner = shop.getUser();
        if (owner.getRole() == UserRole.BUYER) {
            owner.setRole(UserRole.SELLER);
            userRepository.save(owner);
        }

        return ShopResponse.from(shopRepository.save(shop));
    }

    @Transactional
    public ShopResponse rejectShop(Long shopId) {
        Shop shop = getShopOrThrow(shopId);
        if (shop.getIsApproved() != ShopStatus.PENDING) {
            throw new BadRequestException("Chỉ có thể từ chối cửa hàng đang chờ duyệt");
        }
        shop.setIsApproved(ShopStatus.REJECTED);
        return ShopResponse.from(shopRepository.save(shop));
    }

    @Transactional
    public ShopResponse banMyShop(Long userId) {
        Shop shop = shopRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa có cửa hàng"));
        if (shop.getIsApproved() != ShopStatus.ACTIVE) {
            throw new BadRequestException("Chỉ có thể khóa cửa hàng đang ở trạng thái hoạt động");
        }
        return banShopInternal(shop);
    }

    @Transactional
    public ShopResponse banShop(Long shopId) {
        Shop shop = getShopOrThrow(shopId);
        return banShopInternal(shop);
    }

    private ShopResponse banShopInternal(Shop shop) {
        if (shop.getIsApproved() == ShopStatus.BANNED) {
            throw new BadRequestException("Cửa hàng đã bị khóa trước đó");
        }
        shop.setIsApproved(ShopStatus.BANNED);
        Shop saved = shopRepository.save(shop);
        productRepository.deactivateAllByShopId(saved.getId());
        return ShopResponse.from(saved);
    }

    private Shop getShopOrThrow(Long shopId) {
        return shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cửa hàng"));
    }

    private void ensureNotBanned(Shop shop) {
        if (shop.getIsApproved() == ShopStatus.BANNED) {
            throw new BadRequestException("Cửa hàng đang bị khóa, không thể chỉnh sửa thông tin");
        }
    }
}
