package com.shopmini.catalog.config;

import com.shopmini.catalog.dto.ProductDetailsJson;
import com.shopmini.catalog.dto.ProductSpecItem;
import com.shopmini.catalog.entity.Brand;
import com.shopmini.catalog.entity.Category;
import com.shopmini.catalog.entity.Product;
import com.shopmini.catalog.entity.ProductReview;
import com.shopmini.catalog.entity.ProductVariant;
import com.shopmini.catalog.repository.BrandRepository;
import com.shopmini.catalog.repository.CategoryRepository;
import com.shopmini.catalog.repository.ProductRepository;
import com.shopmini.catalog.repository.ProductReviewRepository;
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

    private static final String SAFE_IPHONE_IMG =
            "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?auto=format&fit=crop&w=800&q=80";

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final ProductReviewRepository reviewRepository;

    public CatalogDataSeeder(
            CategoryRepository categoryRepository,
            BrandRepository brandRepository,
            ProductRepository productRepository,
            ProductReviewRepository reviewRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.reviewRepository = reviewRepository;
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

        List<String> techCommitments = List.of(
                "Máy mới 100%, nguyên seal chính hãng đầy đủ phụ kiện từ nhà sản xuất.",
                "1 ĐỔI 1 trong 30 ngày nếu có lỗi phần cứng từ nhà sản xuất. Bảo hành chính hãng 12 tháng.",
                "Trọn bộ sản phẩm: Thiết bị, cáp sạc chính hãng, sách hướng dẫn sử dụng.",
                "Giá sản phẩm đã bao gồm thuế VAT, hỗ trợ xuất hóa đơn điện tử nhanh chóng."
        );

        List<String> fashionCommitments = List.of(
                "Sản phẩm chính hãng 100%, kiểm định chất lượng kỹ lưỡng trước khi đóng gói.",
                "Hỗ trợ đổi size miễn phí trong 30 ngày ngay cả khi đã thử sản phẩm.",
                "Giao hàng nhanh toàn quốc, kiểm tra hàng trước khi thanh toán COD.",
                "Giá đã bao gồm VAT, hỗ trợ xuất hóa đơn điện tử theo yêu cầu."
        );

        List<String> defaultPromos = List.of(
                "Nhập mã SHOPMINI10 giảm ngay 10% (tối đa 500.000 ₫ cho đơn từ 500.000 ₫).",
                "Nhập mã GIAM50K giảm trực tiếp 50.000 ₫ cho đơn hàng từ 300.000 ₫.",
                "Miễn phí giao hàng nhanh 2 giờ nội thành cho đơn hàng từ 300.000 ₫.",
                "Hỗ trợ trả góp 0% lãi suất qua thẻ tín dụng kỳ hạn 6 – 12 tháng."
        );

        seedOrEnrichProduct(phone, apple, "iPhone 16 Pro Max", "iphone-16-pro-max",
                "iPhone 16 Pro Max khung Titan bền bỉ, chip A18 Pro hiệu năng vượt trội, camera 48MP chuyên nghiệp.",
                32_990_000L,
                SAFE_IPHONE_IMG,
                List.of(
                        new ProductSpecItem("Kích thước màn hình", "6.9 inch Super Retina XDR OLED"),
                        new ProductSpecItem("Tần số quét", "ProMotion 120Hz thích ứng, Always-On Display"),
                        new ProductSpecItem("Chipset", "Apple A18 Pro 6 lõi (tiến trình 3nm)"),
                        new ProductSpecItem("Camera sau", "Chính 48MP Fusion + Góc siêu rộng 48MP + Tele 12MP 5x"),
                        new ProductSpecItem("Camera trước", "12MP TrueDepth f/1.9, tự động lấy nét"),
                        new ProductSpecItem("Bộ nhớ trong", "256GB / 512GB NVMe"),
                        new ProductSpecItem("Pin & Sạc", "Phát video đến 33 giờ, sạc nhanh USB-C & MagSafe 25W"),
                        new ProductSpecItem("Kháng nước, bụi", "Chuẩn IP68 (độ sâu 6m trong 30 phút)"),
                        new ProductSpecItem("Chất liệu khung", "Titan Cấp 5 cao cấp, mặt kính Ceramic Shield")
                ),
                techCommitments,
                List.of(
                        "Thiết kế khung Titan Cấp 5 siêu nhẹ, viền màn hình mỏng nhất từng có trên iPhone.",
                        "Chip A18 Pro 3nm tối ưu cho Apple Intelligence, quay phim 4K 120fps Dolby Vision.",
                        "Nút Điều Khiển Camera chuyên dụng giúp lấy nét, zoom và chụp nhanh tức thì.",
                        "Thời lượng pin ấn tượng nhất dòng iPhone — xem video liên tục lên đến 33 giờ."
                ),
                defaultPromos,
                List.of(
                        variant("IP16PM-256-TITAN", "256GB - Titan Tự Nhiên", "{\"storage\":\"256GB\",\"color\":\"Titan Tự Nhiên\"}", 32_990_000L, 35),
                        variant("IP16PM-512-BLACK", "512GB - Titan Đen", "{\"storage\":\"512GB\",\"color\":\"Titan Đen\"}", 38_990_000L, 25)
                ));

        seedOrEnrichProduct(phone, samsung, "Samsung Galaxy S24 Ultra", "samsung-galaxy-s24-ultra",
                "Galaxy S24 Ultra tích hợp Galaxy AI, bút S Pen tiện lợi và camera zoom quang học 5x sắc nét.",
                27_490_000L,
                "https://images.unsplash.com/photo-1610945415295-d9bbf067e59c?w=800",
                List.of(
                        new ProductSpecItem("Kích thước màn hình", "6.8 inch Dynamic AMOLED 2X QHD+"),
                        new ProductSpecItem("Tần số quét", "120Hz, độ sáng tối đa 2600 nits"),
                        new ProductSpecItem("Chipset", "Snapdragon 8 Gen 3 for Galaxy (4nm)"),
                        new ProductSpecItem("RAM / Bộ nhớ", "12GB RAM · 256GB / 512GB UFS 4.0"),
                        new ProductSpecItem("Camera sau", "200MP chính + 50MP Tele 5x + 10MP Tele 3x + 12MP siêu rộng"),
                        new ProductSpecItem("Pin & Sạc", "5000 mAh, sạc siêu nhanh 45W"),
                        new ProductSpecItem("Tính năng đặc biệt", "Tích hợp bút S Pen, Galaxy AI, kháng nước IP68")
                ),
                techCommitments,
                List.of(
                        "Bộ tính năng Galaxy AI thông minh: Khoanh tròn để tìm kiếm, phiên dịch trực tiếp.",
                        "Camera mắt thần bóng đêm 200MP kết hợp zoom quang học 5x sắc nét mọi khoảng cách.",
                        "Khung viền Titan cao cấp kèm bút S Pen tích hợp sẵn ngay trong thân máy.",
                        "Màn hình phẳng Corning Gorilla Armor chống phản chiếu vượt trội ngoài trời."
                ),
                defaultPromos,
                List.of(
                        variant("S24U-256-GRAY", "256GB - Xám Titan", "{\"storage\":\"256GB\",\"color\":\"Xám Titan\"}", 27_490_000L, 30),
                        variant("S24U-512-VIOLET", "512GB - Tím Titan", "{\"storage\":\"512GB\",\"color\":\"Tím Titan\"}", 31_490_000L, 20)
                ));

        seedOrEnrichProduct(laptop, apple, "MacBook Air M3 13 inch", "macbook-air-m3-13",
                "MacBook Air M3 siêu mỏng nhẹ, thời lượng pin đến 18 giờ, màn hình Liquid Retina sắc nét.",
                26_990_000L,
                "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=800",
                List.of(
                        new ProductSpecItem("Bộ vi xử lý", "Apple M3 (8 nhân CPU, 8-10 nhân GPU, 16 nhân Neural Engine)"),
                        new ProductSpecItem("Màn hình", "13.6 inch Liquid Retina (2560 x 1664), 500 nits, P3"),
                        new ProductSpecItem("RAM / Ổ cứng", "16GB Unified Memory · SSD 256GB / 512GB"),
                        new ProductSpecItem("Cổng kết nối", "MagSafe 3, 2x Thunderbolt / USB 4, Jack 3.5mm"),
                        new ProductSpecItem("Kết nối không dây", "Wi-Fi 6E, Bluetooth 5.3"),
                        new ProductSpecItem("Thời lượng pin", "Lên đến 18 giờ xem phim, 15 giờ lướt web"),
                        new ProductSpecItem("Trọng lượng", "1.24 kg · Độ mỏng 11.3 mm")
                ),
                techCommitments,
                List.of(
                        "Chip Apple M3 mang lại tốc độ xử lý nhanh hơn tới 60% so với thế hệ M1.",
                        "Thiết kế vỏ nhôm nguyên khối không quạt tản nhiệt — vận hành êm ái tuyệt đối.",
                        "Hỗ trợ xuất đồng thời 2 màn hình rời khi gập máy, cực tiện cho lập trình viên.",
                        "Pin 18 giờ bền bỉ cho cả ngày học tập và làm việc không cần mang theo sạc."
                ),
                defaultPromos,
                List.of(
                        variant("MBA-M3-16-256-MID", "16GB / 256GB - Đêm Xanh Thẳm", "{\"ram\":\"16GB\",\"ssd\":\"256GB\",\"color\":\"Đêm Xanh Thẳm\"}", 26_990_000L, 25),
                        variant("MBA-M3-16-512-SLV", "16GB / 512GB - Bạc", "{\"ram\":\"16GB\",\"ssd\":\"512GB\",\"color\":\"Bạc\"}", 31_990_000L, 20)
                ));

        seedOrEnrichProduct(laptop, samsung, "Samsung Galaxy Book4 Pro", "samsung-galaxy-book4-pro",
                "Màn hình cảm ứng Dynamic AMOLED 2X 120Hz, vi xử lý Intel Core Ultra mạnh mẽ cho công việc di động.",
                34_990_000L,
                "https://images.unsplash.com/photo-1588872657578-7efd1f1555ed?w=800",
                List.of(
                        new ProductSpecItem("Bộ vi xử lý", "Intel Core Ultra 7 155H (tích hợp NPU AI)"),
                        new ProductSpecItem("Màn hình", "14 inch Dynamic AMOLED 2X 3K (2880 x 1800), 120Hz cảm ứng"),
                        new ProductSpecItem("RAM / Ổ cứng", "16GB LPDDR5X · SSD 512GB NVMe PCIe Gen4"),
                        new ProductSpecItem("Đồ họa", "Intel Arc Graphics tích hợp"),
                        new ProductSpecItem("Âm thanh", "Hệ thống 4 loa AKG hỗ trợ Dolby Atmos"),
                        new ProductSpecItem("Trọng lượng", "1.23 kg · Mỏng 11.6 mm")
                ),
                techCommitments,
                List.of(
                        "Màn hình cảm ứng Dynamic AMOLED 2X 3K 120Hz chống chói chuẩn màu 120% DCI-P3.",
                        "Vi xử lý Intel Core Ultra tích hợp NPU tăng tốc các tác vụ AI thế hệ mới.",
                        "Kết nối liền mạch hệ sinh thái Galaxy (Multi Control, Second Screen, Quick Share)."
                ),
                defaultPromos,
                List.of(
                        variant("GB4P-16-512-GRAY", "16GB / 512GB - Xám Nguyệt Thực", "{\"ram\":\"16GB\",\"ssd\":\"512GB\",\"color\":\"Xám\"}", 34_990_000L, 20)
                ));

        seedOrEnrichProduct(accessory, sony, "Tai nghe Sony WH-1000XM5", "sony-wh-1000xm5",
                "Tai nghe chụp tai chống ồn chủ động hàng đầu, 8 micro đàm thoại trong trẻo và pin 30 giờ.",
                7_490_000L,
                "https://images.unsplash.com/photo-1618366712010-f4ae9c647dcb?w=800",
                List.of(
                        new ProductSpecItem("Công nghệ chống ồn", "2 bộ xử lý V1 + QN1, 8 micro khử ồn chủ động"),
                        new ProductSpecItem("Driver âm thanh", "30mm màng sợi carbon, hỗ trợ LDAC & Hi-Res Audio"),
                        new ProductSpecItem("Thời lượng pin", "30 giờ (bật ANC) / 40 giờ (tắt ANC)"),
                        new ProductSpecItem("Sạc nhanh", "Sạc 3 phút nghe nhạc 3 giờ (USB-C PD)"),
                        new ProductSpecItem("Kết nối", "Bluetooth 5.2 đa điểm (2 thiết bị cùng lúc), Jack 3.5mm"),
                        new ProductSpecItem("Trọng lượng", "250g, đệm tai da mềm êm ái")
                ),
                techCommitments,
                List.of(
                        "Khả năng chống ồn chủ động dẫn đầu phân khúc với 8 micro và bộ xử lý kép.",
                        "Chất âm Hi-Res Audio hỗ trợ codec LDAC cùng công nghệ nâng cấp DSEE Extreme.",
                        "Tự động tạm dừng nhạc khi tháo tai nghe hoặc khi bạn bắt đầu nói chuyện (Speak-to-Chat)."
                ),
                defaultPromos,
                List.of(
                        variant("SONY-XM5-BLK", "Màu Đen Nhám", "{\"color\":\"Đen Nhám\"}", 7_490_000L, 40),
                        variant("SONY-XM5-SLV", "Màu Bạc Platinum", "{\"color\":\"Bạc\"}", 7_490_000L, 30)
                ));

        seedOrEnrichProduct(accessory, apple, "AirPods Pro 2 USB-C", "airpods-pro-2-usb-c",
                "Tai nghe không dây chip H2, chống ồn chủ động gấp đôi và hộp sạc MagSafe cổng USB-C.",
                5_790_000L,
                "https://images.unsplash.com/photo-1600294037681-c80b4cb5b434?w=800",
                List.of(
                        new ProductSpecItem("Chip âm thanh", "Apple H2 + Chip U1 định vị chính xác trong hộp sạc"),
                        new ProductSpecItem("Chống ồn & Xuyên âm", "ANC gấp 2x, Âm thanh thích ứng (Adaptive Audio)"),
                        new ProductSpecItem("Thời lượng pin", "6 giờ (tai nghe) · 30 giờ kèm hộp sạc MagSafe USB-C"),
                        new ProductSpecItem("Kháng nước, bụi", "Chuẩn IP54 cho cả tai nghe và hộp sạc"),
                        new ProductSpecItem("Điều khiển", "Cảm ứng lực & vuốt tăng giảm âm lượng trực tiếp trên thân")
                ),
                techCommitments,
                List.of(
                        "Chip Apple H2 cải thiện khử ồn chủ động gấp 2 lần và âm thanh không gian cá nhân hóa.",
                        "Hộp sạc MagSafe chuẩn USB-C mới, tích hợp loa phát âm thanh tìm kiếm Find My.",
                        "Chế độ nhận biết hội thoại tự động hạ âm lượng khi bạn giao tiếp với người xung quanh."
                ),
                defaultPromos,
                List.of(
                        variant("APP2-USBC-WHT", "Bản USB-C - Trắng", "{\"color\":\"Trắng\",\"port\":\"USB-C\"}", 5_790_000L, 50)
                ));

        seedOrEnrichProduct(accessory, sony, "Loa Bluetooth Sony SRS-XB33", "sony-srs-xb33",
                "Loa di động Extra Bass chống nước bụi IP67, đèn LED đa sắc và thời lượng pin 24 giờ.",
                3_290_000L,
                "https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?w=800",
                List.of(
                        new ProductSpecItem("Công nghệ âm thanh", "EXTRA BASS, X-Balanced Speaker Unit, LIVE SOUND"),
                        new ProductSpecItem("Chống nước, bụi", "Chuẩn IP67 (chống nước mặn, chống gỉ sét, chống sốc)"),
                        new ProductSpecItem("Thời lượng pin", "Lên đến 24 giờ (14 giờ ở chế độ EXTRA BASS)"),
                        new ProductSpecItem("Kết nối", "Bluetooth 5.0, NFC một chạm, Party Connect (tối đa 100 loa)"),
                        new ProductSpecItem("Tiện ích", "Đèn LED viền theo nhịp nhạc, cổng USB sạc ngược điện thoại")
                ),
                techCommitments,
                List.of(
                        "Âm trầm EXTRA BASS uy lực kết hợp màng loa X-Balanced giảm méo tiếng tối đa.",
                        "Bền bỉ chuẩn IP67 — thoải mái mang đi biển, hồ bơi và dã ngoại ngoài trời.",
                        "Pin 24 giờ kiêm pin sạc dự phòng cho điện thoại qua cổng USB-A tiện lợi."
                ),
                defaultPromos,
                List.of(
                        variant("SONY-XB33-BLK", "Màu Đen", "{\"color\":\"Đen\"}", 3_290_000L, 30),
                        variant("SONY-XB33-BLU", "Màu Xanh Dương", "{\"color\":\"Xanh Dương\"}", 3_290_000L, 25)
                ));

        seedOrEnrichProduct(fashion, coolmate, "Áo Thun Nam Cotton Compact Coolmate", "ao-thun-cotton-compact-coolmate",
                "Chất liệu 100% Cotton Compact mềm mịn, chống xù lông, co giãn 4 chiều thoải mái cả ngày.",
                259_000L,
                "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=800",
                List.of(
                        new ProductSpecItem("Chất liệu", "95% Cotton Compact cao cấp + 5% Spandex"),
                        new ProductSpecItem("Định lượng vải", "220 GSM — dày dặn đứng form nhưng vẫn thoáng mát"),
                        new ProductSpecItem("Kiểu dáng", "Regular Fit hiện đại, dễ phối đồ"),
                        new ProductSpecItem("Tính năng vải", "Chống xù lông, mềm mịn, thấm hút mồ hôi tốt"),
                        new ProductSpecItem("Xuất xứ", "Thiết kế & sản xuất tại Việt Nam")
                ),
                fashionCommitments,
                List.of(
                        "Sợi Cotton Compact chải kỹ giúp bề mặt vải láng mịn, hạn chế xù lông sau nhiều lần giặt.",
                        "Pha 5% Spandex mang lại độ co giãn 4 chiều thoải mái vận động suốt cả ngày.",
                        "Cổ áo bo rib dày dặn chống bai dão, giữ form chuẩn đẹp."
                ),
                defaultPromos,
                List.of(
                        variant("CM-TSHIRT-BLK-M", "Đen - Size M", "{\"color\":\"Đen\",\"size\":\"M\"}", 259_000L, 60),
                        variant("CM-TSHIRT-BLK-L", "Đen - Size L", "{\"color\":\"Đen\",\"size\":\"L\"}", 259_000L, 60),
                        variant("CM-TSHIRT-WHT-L", "Trắng - Size L", "{\"color\":\"Trắng\",\"size\":\"L\"}", 259_000L, 50)
                ));

        seedOrEnrichProduct(fashion, coolmate, "Áo Polo Nam Thể Thao ProMax Coolmate", "ao-polo-the-thao-promax-coolmate",
                "Công nghệ thấm hút nhanh ExDry, thoáng khí tối ưu cho hoạt động thể thao và mặc hằng ngày.",
                329_000L,
                "https://images.unsplash.com/photo-1586790170083-2f9ceadc732d?w=800",
                List.of(
                        new ProductSpecItem("Chất liệu", "100% Polyester tính năng công nghệ ExDry"),
                        new ProductSpecItem("Tính năng nổi bật", "Nhanh khô, thoáng khí, chống nhăn hiệu quả"),
                        new ProductSpecItem("Kiểu dáng", "Regular Fit năng động, cổ bẻ thanh lịch"),
                        new ProductSpecItem("Phù hợp", "Thể thao, đi làm công sở, dạo phố hằng ngày"),
                        new ProductSpecItem("Xuất xứ", "Thiết kế & sản xuất tại Việt Nam")
                ),
                fashionCommitments,
                List.of(
                        "Công nghệ ExDry đẩy ẩm ra bề mặt vải cực nhanh, luôn giữ cơ thể khô thoáng.",
                        "Trọng lượng siêu nhẹ, không nhăn nhàu — giặt máy thoải mái không cần ủi.",
                        "Phom dáng lịch sự, vừa mặc tập thể thao vừa dễ phối mặc đi làm."
                ),
                defaultPromos,
                List.of(
                        variant("CM-POLO-NAVY-M", "Xanh Navy - Size M", "{\"color\":\"Xanh Navy\",\"size\":\"M\"}", 329_000L, 45),
                        variant("CM-POLO-NAVY-XL", "Xanh Navy - Size XL", "{\"color\":\"Xanh Navy\",\"size\":\"XL\"}", 329_000L, 40)
                ));

        seedInitialReviews();
        log.info("Catalog seed & product detail enrichment check completed.");
    }

    private void seedInitialReviews() {
        if (reviewRepository.count() > 0) {
            return;
        }
        List<Product> allProducts = productRepository.findAll();
        for (Product p : allProducts) {
            if ("iphone-16-pro-max".equals(p.getSlug())) {
                saveReview(p.getId(), 2L, "Phạm Minh Tuấn", 5, 5, 5, 5,
                        "Máy đẹp xuất sắc, khung Titan cầm nhẹ tay hơn hẳn đời cũ. Giao nhanh 2 giờ, đóng gói cẩn thận, nguyên seal chính hãng!",
                        "Shop Mini cảm ơn anh Tuấn đã tin tưởng mua sắm! Chúc anh có trải nghiệm thật tuyệt vời cùng iPhone 16 Pro Max ạ.");
                saveReview(p.getId(), 3L, "Nguyễn Thảo Vy", 5, 5, 5, 5,
                        "Áp mã SHOPMINI10 giảm được 500k quá hời. Camera chụp thiếu sáng cực kỳ sắc nét, pin dùng cả ngày thoải mái.",
                        null);
                saveReview(p.getId(), 4L, "Lê Hoàng Nam", 4, 5, 4, 5,
                        "Hiệu năng cực mạnh, màn hình 120Hz mượt mà. Giao hàng nhanh đúng hẹn, nhân viên tư vấn nhiệt tình.",
                        "Cảm ơn anh Nam đã đánh giá! Shop Mini luôn sẵn sàng hỗ trợ anh trong suốt quá trình sử dụng ạ.");
            } else {
                saveReview(p.getId(), 2L, "Trần Quốc Bảo", 5, 5, 5, 5,
                        "Sản phẩm đúng mô tả, chính hãng 100%, đóng gói chắc chắn và giao hàng rất nhanh.",
                        "Shop Mini cảm ơn anh Bảo đã ủng hộ! Rất mong được phục vụ anh trong những đơn hàng tiếp theo.");
                saveReview(p.getId(), 3L, "Vũ Lan Anh", 5, 5, 4, 5,
                        "Chất lượng hoàn thiện tốt, giá hợp lý khi áp thêm mã giảm giá. Sẽ giới thiệu cho bạn bè.",
                        null);
            }
        }
    }

    private void saveReview(
            Long productId,
            Long userId,
            String reviewerName,
            int rating,
            int perf,
            int bat,
            int qual,
            String comment,
            String adminReply
    ) {
        ProductReview r = new ProductReview();
        r.setProductId(productId);
        r.setUserId(userId);
        r.setReviewerName(reviewerName);
        r.setRating(rating);
        r.setPerformanceRating(perf);
        r.setBatteryRating(bat);
        r.setQualityRating(qual);
        r.setComment(comment);
        r.setVerifiedPurchase(true);
        if (adminReply != null) {
            r.setAdminReply(adminReply);
            r.setRepliedAt(java.time.Instant.now());
        }
        reviewRepository.save(r);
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

    private void seedOrEnrichProduct(
            Category category,
            Brand brand,
            String name,
            String slug,
            String description,
            long basePriceVnd,
            String thumbnailUrl,
            List<ProductSpecItem> specifications,
            List<String> commitments,
            List<String> highlights,
            List<String> promotions,
            List<ProductVariant> variants
    ) {
        Product existing = productRepository.findBySlug(slug).orElse(null);
        if (existing != null) {
            boolean changed = false;
            if (existing.getSpecificationsJson() == null || existing.getSpecificationsJson().isBlank()) {
                existing.setSpecificationsJson(ProductDetailsJson.writeSpecs(specifications));
                changed = true;
            }
            if (existing.getCommitmentsJson() == null || existing.getCommitmentsJson().isBlank()) {
                existing.setCommitmentsJson(ProductDetailsJson.writeStrings(commitments));
                changed = true;
            }
            if (existing.getHighlightsJson() == null || existing.getHighlightsJson().isBlank()) {
                existing.setHighlightsJson(ProductDetailsJson.writeStrings(highlights));
                changed = true;
            }
            if (existing.getPromotionsJson() == null || existing.getPromotionsJson().isBlank()) {
                existing.setPromotionsJson(ProductDetailsJson.writeStrings(promotions));
                changed = true;
            }
            if (existing.getThumbnailUrl() != null && existing.getThumbnailUrl().contains("photo-1695048133142-1a20484d2569")) {
                existing.setThumbnailUrl(thumbnailUrl);
                changed = true;
            }
            if (changed) {
                productRepository.save(existing);
            }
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
        product.setSpecificationsJson(ProductDetailsJson.writeSpecs(specifications));
        product.setCommitmentsJson(ProductDetailsJson.writeStrings(commitments));
        product.setHighlightsJson(ProductDetailsJson.writeStrings(highlights));
        product.setPromotionsJson(ProductDetailsJson.writeStrings(promotions));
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
