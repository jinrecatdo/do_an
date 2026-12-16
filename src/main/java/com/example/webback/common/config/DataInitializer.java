package com.example.webback.common.config;

import com.example.webback.category.Category;
import com.example.webback.category.CategoryRepository;
import com.example.webback.product.Product;
import com.example.webback.product.ProductImage;
import com.example.webback.product.ProductRepository;
import com.example.webback.shop.Shop;
import com.example.webback.shop.ShopRepository;
import com.example.webback.shop.ShopStatus;
import com.example.webback.user.User;
import com.example.webback.user.UserRepository;
import com.example.webback.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        seedUserIfMissing("admin", "admin@example.com", "Admin@123", "Quản trị viên", UserRole.ADMIN);
        seedUserIfMissing("buyer1", "buyer1@example.com", "Buyer@123", "Người mua mẫu", UserRole.BUYER);

        User seller1 = seedUserIfMissing("seller1", "seller1@example.com", "Seller@123", "Người bán TechZone", UserRole.SELLER);
        User seller2 = seedUserIfMissing("seller2", "seller2@example.com", "Seller@123", "Người bán FashionHub", UserRole.SELLER);
        User seller3 = seedUserIfMissing("seller3", "seller3@example.com", "Seller@123", "Người bán HomeStore", UserRole.SELLER);

        Shop shop1 = seedShopIfMissing(seller1, "TechZone Official", "Chuyên phụ kiện & thiết bị công nghệ", "Hà Nội", "0901111111");
        Shop shop2 = seedShopIfMissing(seller2, "Fashion Hub VN", "Thời trang nam nữ chính hãng", "TP. Hồ Chí Minh", "0902222222");
        Shop shop3 = seedShopIfMissing(seller3, "Home & Living Store", "Đồ gia dụng thông minh", "Đà Nẵng", "0903333333");

        Category catTech = seedCategoryIfMissing("Điện tử & Phụ kiện", 1);
        Category catFashion = seedCategoryIfMissing("Thời trang", 2);
        Category catHome = seedCategoryIfMissing("Gia dụng", 3);

        if (productRepository.count() == 0) {
            seedProduct(shop1, catTech, "Tai nghe Bluetooth ANC", "Chống ồn chủ động, pin 30h",
                    new BigDecimal("1290000"), 50, "https://res.cloudinary.com/demo/image/upload/sample.jpg");
            seedProduct(shop1, catTech, "Bàn phím cơ không dây 75%", "Hotswap, LED RGB, 3 mode kết nối",
                    new BigDecimal("1650000"), 30, "https://res.cloudinary.com/demo/image/upload/sample.jpg");

            seedProduct(shop2, catFashion, "Áo thun Cotton Compact", "Vải cotton 100% thoáng mát",
                    new BigDecimal("250000"), 100, "https://res.cloudinary.com/demo/image/upload/sample.jpg");
            seedProduct(shop2, catFashion, "Quần Jeans Slim Fit", "Co giãn nhẹ, form chuẩn",
                    new BigDecimal("520000"), 60, "https://res.cloudinary.com/demo/image/upload/sample.jpg");

            seedProduct(shop3, catHome, "Bình giữ nhiệt Inox 304", "Dung tích 750ml, giữ nhiệt 12h",
                    new BigDecimal("320000"), 80, "https://res.cloudinary.com/demo/image/upload/sample.jpg");
        }
    }

    private User seedUserIfMissing(String username, String email, String rawPassword, String fullName, UserRole role) {
        return userRepository.findByUsername(username).orElseGet(() -> {
            User user = User.builder()
                    .username(username)
                    .email(email)
                    .passwordHash(passwordEncoder.encode(rawPassword))
                    .fullName(fullName)
                    .role(role)
                    .isActive(true)
                    .build();
            return userRepository.save(user);
        });
    }

    private Shop seedShopIfMissing(User owner, String shopName, String description, String address, String phone) {
        return shopRepository.findByUserId(owner.getId()).orElseGet(() -> {
            Shop shop = Shop.builder()
                    .user(owner)
                    .shopName(shopName)
                    .description(description)
                    .address(address)
                    .phone(phone)
                    .isApproved(ShopStatus.ACTIVE)
                    .build();
            return shopRepository.save(shop);
        });
    }

    private Category seedCategoryIfMissing(String name, int sortOrder) {
        return categoryRepository.findAll().stream()
                .filter(c -> c.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> categoryRepository.save(Category.builder()
                        .name(name)
                        .sortOrder(sortOrder)
                        .isActive(true)
                        .build()));
    }

    private void seedProduct(Shop shop, Category category, String name, String description,
                             BigDecimal price, int stockQuantity, String imageUrl) {
        Product product = Product.builder()
                .shop(shop)
                .category(category)
                .name(name)
                .description(description)
                .price(price)
                .stockQuantity(stockQuantity)
                .isActive(true)
                .build();
        product.getImages().add(ProductImage.builder()
                .product(product)
                .imageUrl(imageUrl)
                .isPrimary(true)
                .sortOrder(0)
                .build());
        productRepository.save(product);
    }
}
