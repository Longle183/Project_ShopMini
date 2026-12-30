package com.shopmini.catalog.config;

import com.shopmini.catalog.entity.Brand;
import com.shopmini.catalog.entity.Category;
import com.shopmini.catalog.entity.Product;
import com.shopmini.catalog.entity.ProductVariant;
import com.shopmini.catalog.repository.BrandRepository;
import com.shopmini.catalog.repository.CategoryRepository;
import com.shopmini.catalog.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
public class CatalogDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogDataSeeder.class);

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;

    public CatalogDataSeeder(
            CategoryRepository categoryRepository,
            BrandRepository brandRepository,
            ProductRepository productRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Category phone = ensureCategory("Điện thoại", "dien-thoai",
                "Điện thoại thông minh chính hãng bảo hành toàn quốc",
                "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=600");
        Category laptop = ensureCategory("Laptop", "laptop",
                "Máy tính xách tay học tập, văn phòng và đồ họa",
                "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=600");
        Category accessory = ensureCategory("Phụ kiện", "phu-kien",
                "Tai nghe, sạc nhanh và phụ kiện công nghệ",
                "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=600");
        Category fashion = ensureCategory("Thời trang", "thoi-trang",
                "Trang phục nam nữ tối giản, chất liệu thoáng mát",
                "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=600");

        Brand apple = ensureBrand("Apple", "apple",
                "Thiết bị công nghệ cao cấp từ Apple",
                "https://images.unsplash.com/photo-1611186871348-b1ce696e52c9?w=300");
        Brand samsung = ensureBrand("Samsung", "samsung",
                "Hệ sinh thái thiết bị di động và điện tử Samsung",
                "https://images.unsplash.com/photo-1610945265064-0e34e5519bbf?w=300");
        Brand sony = ensureBrand("Sony", "sony",
                "Thiết bị âm thanh và công nghệ giải trí Sony",
                "https://images.unsplash.com/photo-1546435770-a3e426bf472b?w=300");
        Brand coolmate = ensureBrand("Coolmate", "coolmate",
                "Thương hiệu thời trang cơ bản Việt Nam",
                "https://images.unsplash.com/photo-1523381210434-271e8be1f52b?w=300");

        if (productRepository.count() > 0) {
            return;
        }

        seedProduct(phone, apple, "iPhone 16 Pro Max", "iphone-16-pro-max",
                "iPhone 16 Pro Max khung Titan bền bỉ, chip A18 Pro hiệu năng vượt trội, camera 48MP chuyên nghiệp.",
                32_990_000L,
                "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?auto=format&fit=crop&w=800&q=80",
                List.of(
                        variant("IP16PM-256-TITAN", "256GB - Titan Tự Nhiên", "{\"storage\":\"256GB\",\"color\":\"Titan Tự Nhiên\"}", 32_990_000L, 35),
                        variant("IP16PM-512-BLACK", "512GB - Titan Đen", "{\"storage\":\"512GB\",\"color\":\"Titan Đen\"}", 38_990_000L, 25)
                ));

        seedProduct(phone, samsung, "Samsung Galaxy S24 Ultra", "samsung-galaxy-s24-ultra",
                "Galaxy S24 Ultra tích hợp Galaxy AI, bút S Pen tiện lợi và camera zoom quang học 5x sắc nét.",
                27_490_000L,
                "https://images.unsplash.com/photo-1610945415295-d9bbf067e59c?w=800",
                List.of(
                        variant("S24U-256-GRAY", "256GB - Xám Titan", "{\"storage\":\"256GB\",\"color\":\"Xám Titan\"}", 27_490_000L, 30),
                        variant("S24U-512-VIOLET", "512GB - Tím Titan", "{\"storage\":\"512GB\",\"color\":\"Tím Titan\"}", 31_490_000L, 20)
                ));

        seedProduct(laptop, apple, "MacBook Air M3 13 inch", "macbook-air-m3-13",
                "MacBook Air M3 siêu mỏng nhẹ, thời lượng pin đến 18 giờ, màn hình Liquid Retina sắc nét.",
                26_990_000L,
                "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=800",
                List.of(
                        variant("MBA-M3-16-256-MID", "16GB / 256GB - Đêm Xanh Thẳm", "{\"ram\":\"16GB\",\"ssd\":\"256GB\",\"color\":\"Đêm Xanh Thẳm\"}", 26_990_000L, 25),
                        variant("MBA-M3-16-512-SLV", "16GB / 512GB - Bạc", "{\"ram\":\"16GB\",\"ssd\":\"512GB\",\"color\":\"Bạc\"}", 31_990_000L, 20)
                ));

        seedProduct(laptop, samsung, "Samsung Galaxy Book4 Pro", "samsung-galaxy-book4-pro",
                "Màn hình cảm ứng Dynamic AMOLED 2X 120Hz, vi xử lý Intel Core Ultra mạnh mẽ cho công việc di động.",
                34_990_000L,
                "https://images.unsplash.com/photo-1588872657578-7efd1f1555ed?w=800",
                List.of(
                        variant("GB4P-16-512-GRAY", "16GB / 512GB - Xám Nguyệt Thực", "{\"ram\":\"16GB\",\"ssd\":\"512GB\",\"color\":\"Xám\"}", 34_990_000L, 20)
                ));

        seedProduct(accessory, sony, "Tai nghe Sony WH-1000XM5", "sony-wh-1000xm5",
                "Tai nghe chụp tai chống ồn chủ động hàng đầu, 8 micro đàm thoại trong trẻo và pin 30 giờ.",
                7_490_000L,
                "https://images.unsplash.com/photo-1618366712010-f4ae9c647dcb?w=800",
                List.of(
                        variant("SONY-XM5-BLK", "Màu Đen Nhám", "{\"color\":\"Đen Nhám\"}", 7_490_000L, 40),
                        variant("SONY-XM5-SLV", "Màu Bạc Platinum", "{\"color\":\"Bạc\"}", 7_490_000L, 30)
                ));

        seedProduct(accessory, apple, "AirPods Pro 2 USB-C", "airpods-pro-2-usb-c",
                "Tai nghe không dây chip H2, chống ồn chủ động gấp đôi và hộp sạc MagSafe cổng USB-C.",
                5_790_000L,
                "https://images.unsplash.com/photo-1600294037681-c80b4cb5b434?w=800",
                List.of(
                        variant("APP2-USBC-WHT", "Bản USB-C - Trắng", "{\"color\":\"Trắng\",\"port\":\"USB-C\"}", 5_790_000L, 50)
                ));

        seedProduct(accessory, sony, "Loa Bluetooth Sony SRS-XB33", "sony-srs-xb33",
                "Loa di động Extra Bass chống nước bụi IP67, đèn LED đa sắc và thời lượng pin 24 giờ.",
                3_290_000L,
                "https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?w=800",
                List.of(
                        variant("SONY-XB33-BLK", "Màu Đen", "{\"color\":\"Đen\"}", 3_290_000L, 30),
                        variant("SONY-XB33-BLU", "Màu Xanh Dương", "{\"color\":\"Xanh Dương\"}", 3_290_000L, 25)
                ));

        seedProduct(fashion, coolmate, "Áo Thun Nam Cotton Compact Coolmate", "ao-thun-cotton-compact-coolmate",
                "Chất liệu 100% Cotton Compact mềm mịn, chống xù lông, co giãn 4 chiều thoải mái cả ngày.",
                259_000L,
                "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=800",
                List.of(
                        variant("CM-TSHIRT-BLK-M", "Đen - Size M", "{\"color\":\"Đen\",\"size\":\"M\"}", 259_000L, 60),
                        variant("CM-TSHIRT-BLK-L", "Đen - Size L", "{\"color\":\"Đen\",\"size\":\"L\"}", 259_000L, 60),
                        variant("CM-TSHIRT-WHT-L", "Trắng - Size L", "{\"color\":\"Trắng\",\"size\":\"L\"}", 259_000L, 50)
                ));

        seedProduct(fashion, coolmate, "Áo Polo Nam Thể Thao ProMax Coolmate", "ao-polo-the-thao-promax-coolmate",
                "Công nghệ thấm hút nhanh ExDry, thoáng khí tối ưu cho hoạt động thể thao và mặc hằng ngày.",
                329_000L,
                "https://images.unsplash.com/photo-1586790170083-2f9ceadc732d?w=800",
                List.of(
                        variant("CM-POLO-NAVY-M", "Xanh Navy - Size M", "{\"color\":\"Xanh Navy\",\"size\":\"M\"}", 329_000L, 45),
                        variant("CM-POLO-NAVY-XL", "Xanh Navy - Size XL", "{\"color\":\"Xanh Navy\",\"size\":\"XL\"}", 329_000L, 40)
                ));

        log.info("Seeded initial Vietnamese catalog data (4 categories, 4 brands, 9 products)");
    }

    private Category ensureCategory(String name, String slug, String description, String imageUrl) {
        return categoryRepository.findBySlug(slug).orElseGet(() -> {
            Category c = new Category();
            c.setName(name);
            c.setSlug(slug);
            c.setDescription(description);
            c.setImageUrl(imageUrl);
            c.setActive(true);
            return categoryRepository.save(c);
        });
    }

    private Brand ensureBrand(String name, String slug, String description, String logoUrl) {
        return brandRepository.findBySlug(slug).orElseGet(() -> {
            Brand b = new Brand();
            b.setName(name);
            b.setSlug(slug);
            b.setDescription(description);
            b.setLogoUrl(logoUrl);
            b.setActive(true);
            return brandRepository.save(b);
        });
    }

    private void seedProduct(
            Category category,
            Brand brand,
            String name,
            String slug,
            String description,
            long basePriceVnd,
            String thumbnailUrl,
            List<ProductVariant> variants
    ) {
        if (productRepository.existsBySlug(slug)) {
            return;
        }
        Product product = new Product();
        product.setShopId(1L);
        product.setCategory(category);
        product.setBrand(brand);
        product.setName(name);
        product.setSlug(slug);
        product.setDescription(description);
        product.setBasePrice(BigDecimal.valueOf(basePriceVnd));
        product.setThumbnailUrl(thumbnailUrl);
        product.setActive(true);
        for (ProductVariant v : variants) {
            if (v.getImageUrl() == null) {
                v.setImageUrl(thumbnailUrl);
            }
            product.addVariant(v);
        }
        productRepository.save(product);
    }

    private ProductVariant variant(String sku, String variantName, String attributesJson, long priceVnd, int stock) {
        ProductVariant v = new ProductVariant();
        v.setSku(sku);
        v.setVariantName(variantName);
        v.setAttributesJson(attributesJson);
        v.setPrice(BigDecimal.valueOf(priceVnd));
        v.setStockQuantity(stock);
        v.setReservedQuantity(0);
        v.setActive(true);
        return v;
    }
}
