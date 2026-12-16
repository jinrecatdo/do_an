package com.example.webback.product;

import com.example.webback.category.Category;
import com.example.webback.category.CategoryRepository;
import com.example.webback.common.exception.BadRequestException;
import com.example.webback.common.exception.ResourceNotFoundException;
import com.example.webback.common.service.CloudinaryService;
import com.example.webback.product.dto.CreateProductRequest;
import com.example.webback.product.dto.ProductResponse;
import com.example.webback.product.dto.UpdateProductRequest;
import com.example.webback.shop.Shop;
import com.example.webback.shop.ShopRepository;
import com.example.webback.shop.ShopStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private static final int MAX_SECONDARY_IMAGES = 4;

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ShopRepository shopRepository;
    private final CategoryRepository categoryRepository;
    private final CloudinaryService cloudinaryService;

    @Transactional(readOnly = true)
    public Page<ProductResponse> getMyProducts(Long userId, Boolean isActive, String keyword, int page, int size) {
        Shop shop = getActiveSellerShop(userId);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        return productRepository.searchByShop(shop.getId(), isActive, normalizedKeyword, pageable)
                .map(ProductResponse::from);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductDetailForSeller(Long userId, Long productId) {
        return ProductResponse.from(getOwnedProduct(productId, userId));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getProductsForAdmin(
            Boolean isActive,
            Long categoryId,
            Long shopId,
            String keyword,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        String sortField = resolveSortField(sortBy);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, sortField).and(Sort.by(Sort.Direction.DESC, "id")));
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        return productRepository.searchForAdmin(isActive, categoryId, shopId, normalizedKeyword, pageable)
                .map(ProductResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getPublicProducts(
            Long categoryId,
            String keyword,
            BigDecimal minRating,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        String sortField = resolveSortField(sortBy);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, sortField).and(Sort.by(Sort.Direction.DESC, "id")));
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        return productRepository.searchPublicProducts(
                ShopStatus.ACTIVE, categoryId, normalizedKeyword, minRating, pageable
        ).map(ProductResponse::from);
    }

    @Transactional(readOnly = true)
    public ProductResponse getPublicProductDetail(Long productId) {
        Product product = productRepository.findPublicById(productId, ShopStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm"));
        return ProductResponse.from(product);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductDetailForAdmin(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm"));
        return ProductResponse.from(product);
    }

    private String resolveSortField(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return "createdAt";
        }
        return switch (sortBy.trim()) {
            case "price" -> "price";
            case "soldQuantity", "sold" -> "soldQuantity";
            case "avgRating", "rating" -> "avgRating";
            case "createdAt" -> "createdAt";
            default -> throw new BadRequestException("Trường sắp xếp không hợp lệ (chỉ hỗ trợ price, soldQuantity, avgRating, createdAt)");
        };
    }

    @Transactional
    public ProductResponse createProduct(
            Long userId,
            CreateProductRequest request,
            MultipartFile primaryImage,
            List<MultipartFile> secondaryImages
    ) {
        if (primaryImage == null || primaryImage.isEmpty()) {
            throw new BadRequestException("Vui lòng chọn file ảnh chính (thứ tự 0) cho sản phẩm");
        }

        List<MultipartFile> validSecondary = filterNonEmptyFiles(secondaryImages);
        if (validSecondary.size() > MAX_SECONDARY_IMAGES) {
            throw new BadRequestException("Chỉ được thêm tối đa 4 ảnh phụ");
        }

        Shop shop = getActiveSellerShop(userId);
        Category category = resolveCategory(request.getCategoryId());

        Product product = Product.builder()
                .shop(shop)
                .category(category)
                .name(request.getName().trim())
                .description(request.getDescription())
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity())
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();

        String primaryUrl = cloudinaryService.uploadImage(primaryImage, "products");
        product.getImages().add(ProductImage.builder()
                .product(product)
                .imageUrl(primaryUrl)
                .isPrimary(true)
                .sortOrder(0)
                .build());

        for (int i = 0; i < validSecondary.size(); i++) {
            String secondaryUrl = cloudinaryService.uploadImage(validSecondary.get(i), "products");
            product.getImages().add(ProductImage.builder()
                    .product(product)
                    .imageUrl(secondaryUrl)
                    .isPrimary(false)
                    .sortOrder(i + 1)
                    .build());
        }

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long userId, Long productId, UpdateProductRequest request) {
        Product product = getOwnedProduct(productId, userId);

        if (request.getCategoryId() != null) {
            product.setCategory(resolveCategory(request.getCategoryId()));
        }
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        if (request.getStockQuantity() != null) {
            product.setStockQuantity(request.getStockQuantity());
        }
        if (request.getIsActive() != null) {
            product.setIsActive(request.getIsActive());
        }

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateImageByOrder(Long userId, Long productId, int sortOrder, MultipartFile file) {
        if (sortOrder < 0 || sortOrder > MAX_SECONDARY_IMAGES) {
            throw new BadRequestException("Thứ tự ảnh phải từ 0 đến 4 (0 là ảnh chính, 1-4 là ảnh phụ)");
        }
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Vui lòng chọn file ảnh để cập nhật");
        }

        Product product = getOwnedProduct(productId, userId);
        String newImageUrl = cloudinaryService.uploadImage(file, "products");

        product.getImages().stream()
                .filter(img -> Integer.valueOf(sortOrder).equals(img.getSortOrder()))
                .findFirst()
                .ifPresent(existing -> {
                    product.getImages().remove(existing);
                    productImageRepository.delete(existing);
                    productImageRepository.flush();
                });

        boolean isPrimary = sortOrder == 0;
        if (isPrimary) {
            for (ProductImage img : product.getImages()) {
                img.setIsPrimary(false);
            }
        }

        product.getImages().add(ProductImage.builder()
                .product(product)
                .imageUrl(newImageUrl)
                .isPrimary(isPrimary)
                .sortOrder(sortOrder)
                .build());

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateSecondaryImages(Long userId, Long productId, List<MultipartFile> files) {
        List<MultipartFile> validFiles = filterNonEmptyFiles(files);
        if (validFiles.isEmpty() || validFiles.size() > MAX_SECONDARY_IMAGES) {
            throw new BadRequestException("Vui lòng chọn từ 1 đến 4 ảnh phụ");
        }

        Product product = getOwnedProduct(productId, userId);

        List<ProductImage> oldSecondary = product.getImages().stream()
                .filter(img -> img.getSortOrder() != null && img.getSortOrder() >= 1)
                .toList();
        if (!oldSecondary.isEmpty()) {
            product.getImages().removeAll(oldSecondary);
            productImageRepository.deleteAll(oldSecondary);
            productImageRepository.flush();
        }

        for (int i = 0; i < validFiles.size(); i++) {
            String imageUrl = cloudinaryService.uploadImage(validFiles.get(i), "products");
            product.getImages().add(ProductImage.builder()
                    .product(product)
                    .imageUrl(imageUrl)
                    .isPrimary(false)
                    .sortOrder(i + 1)
                    .build());
        }

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse deleteSecondaryImage(Long userId, Long productId, int sortOrder) {
        if (sortOrder == 0) {
            throw new BadRequestException("Không thể xóa ảnh chính ở thứ tự 0, chỉ có thể thay thế ảnh chính");
        }
        if (sortOrder < 1 || sortOrder > MAX_SECONDARY_IMAGES) {
            throw new BadRequestException("Thứ tự ảnh phụ phải từ 1 đến 4");
        }

        Product product = getOwnedProduct(productId, userId);
        ProductImage target = product.getImages().stream()
                .filter(img -> Integer.valueOf(sortOrder).equals(img.getSortOrder()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ảnh phụ ở thứ tự " + sortOrder));

        product.getImages().remove(target);
        productImageRepository.delete(target);
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProductStatus(Long userId, Long productId, Boolean isActive) {
        Product product = getOwnedProduct(productId, userId);
        product.setIsActive(isActive);
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProductStock(Long userId, Long productId, Integer stockQuantity) {
        Product product = getOwnedProduct(productId, userId);
        product.setStockQuantity(stockQuantity);
        return ProductResponse.from(productRepository.save(product));
    }

    private List<MultipartFile> filterNonEmptyFiles(List<MultipartFile> files) {
        if (files == null) {
            return List.of();
        }
        return files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();
    }

    private Shop getActiveSellerShop(Long userId) {
        Shop shop = shopRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa đăng ký cửa hàng"));
        if (shop.getIsApproved() != ShopStatus.ACTIVE) {
            throw new BadRequestException("Cửa hàng chưa được duyệt hoặc đang bị khóa");
        }
        return shop;
    }

    private Product getOwnedProduct(Long productId, Long userId) {
        Shop shop = getActiveSellerShop(userId);
        return productRepository.findByIdAndShopId(productId, shop.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm trong cửa hàng của bạn"));
    }

    private Category resolveCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục"));
    }
}
