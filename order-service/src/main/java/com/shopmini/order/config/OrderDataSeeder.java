package com.shopmini.order.config;

import com.shopmini.order.entity.Coupon;
import com.shopmini.order.entity.DiscountType;
import com.shopmini.order.repository.CouponRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class OrderDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OrderDataSeeder.class);

    private final CouponRepository couponRepository;

    public OrderDataSeeder(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedCouponIfMissing(
                "SHOPMINI10",
                "Giảm 10% tối đa 500.000đ cho đơn từ 500.000đ",
                DiscountType.PERCENTAGE,
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(500_000),
                BigDecimal.valueOf(500_000),
                1000
        );

        seedCouponIfMissing(
                "GIAM50K",
                "Giảm 50.000đ cho đơn từ 300.000đ",
                DiscountType.FIXED,
                BigDecimal.valueOf(50_000),
                BigDecimal.valueOf(300_000),
                null,
                1000
        );
    }

    private void seedCouponIfMissing(
            String code,
            String description,
            DiscountType discountType,
            BigDecimal discountValue,
            BigDecimal minOrderAmount,
            BigDecimal maxDiscountAmount,
            Integer usageLimit
    ) {
        if (couponRepository.findByCodeIgnoreCase(code).isPresent()) {
            return;
        }
        Instant now = Instant.now();
        Coupon coupon = new Coupon();
        coupon.setCode(code);
        coupon.setDescription(description);
        coupon.setDiscountType(discountType);
        coupon.setDiscountValue(discountValue);
        coupon.setMinOrderAmount(minOrderAmount);
        coupon.setMaxDiscountAmount(maxDiscountAmount);
        coupon.setUsageLimit(usageLimit);
        coupon.setUsedCount(0);
        coupon.setValidFrom(now.minus(1, ChronoUnit.DAYS));
        coupon.setValidTo(now.plus(365, ChronoUnit.DAYS));
        coupon.setActive(true);
        couponRepository.save(coupon);
        log.info("Seeded coupon {}", code);
    }
}
