package com.shopmini.order.service;

import com.shopmini.common.exception.AppException;
import com.shopmini.order.dto.CouponRequest;
import com.shopmini.order.dto.CouponResponse;
import com.shopmini.order.dto.CouponValidateResponse;
import com.shopmini.order.dto.PagedResponse;
import com.shopmini.order.entity.Coupon;
import com.shopmini.order.entity.DiscountType;
import com.shopmini.order.repository.CouponRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class CouponService {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    private final CouponRepository couponRepository;

    public CouponService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    public record AppliedCoupon(Coupon coupon, BigDecimal discountAmount) {
    }

    @Transactional(readOnly = true)
    public CouponValidateResponse validateCoupon(String rawCode, BigDecimal orderAmount) {
        String code = normalizeCode(rawCode);
        BigDecimal safeAmount = scaleVnd(orderAmount);

        Coupon coupon = couponRepository.findByCodeIgnoreCase(code).orElse(null);
        if (coupon == null) {
            return new CouponValidateResponse(code, false, BigDecimal.ZERO, safeAmount, "Mã giảm giá không tồn tại");
        }

        String error = checkEligibility(coupon, safeAmount);
        if (error != null) {
            return new CouponValidateResponse(coupon.getCode(), false, BigDecimal.ZERO, safeAmount, error);
        }

        BigDecimal discount = calculateDiscount(coupon, safeAmount);
        BigDecimal finalAmount = safeAmount.subtract(discount).max(BigDecimal.ZERO);
        return new CouponValidateResponse(coupon.getCode(), true, discount, finalAmount, "Áp dụng mã giảm giá thành công");
    }

    @Transactional
    public AppliedCoupon validateAndLockCoupon(String rawCode, BigDecimal orderAmount) {
        String code = normalizeCode(rawCode);
        BigDecimal safeAmount = scaleVnd(orderAmount);

        Coupon coupon = couponRepository.findByCodeIgnoreCaseForUpdate(code)
                .orElseThrow(() -> AppException.badRequest("Mã giảm giá không tồn tại: " + code));

        String error = checkEligibility(coupon, safeAmount);
        if (error != null) {
            throw AppException.badRequest(error);
        }

        BigDecimal discount = calculateDiscount(coupon, safeAmount);
        return new AppliedCoupon(coupon, discount);
    }

    @Transactional(readOnly = true)
    public List<CouponResponse> getAvailableCoupons() {
        Instant now = Instant.now();
        return couponRepository.findAll().stream()
                .filter(Coupon::isActive)
                .filter(c -> c.getValidFrom() == null || !now.isBefore(c.getValidFrom()))
                .filter(c -> c.getValidTo() == null || !now.isAfter(c.getValidTo()))
                .filter(c -> c.getUsageLimit() == null || c.getUsedCount() < c.getUsageLimit())
                .map(CouponResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<CouponResponse> getAllCoupons(Pageable pageable) {
        return PagedResponse.from(couponRepository.findAll(pageable), CouponResponse::from);
    }

    @Transactional(readOnly = true)
    public CouponResponse getCouponById(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy mã giảm giá"));
        return CouponResponse.from(coupon);
    }

    @Transactional
    public CouponResponse createCoupon(CouponRequest request) {
        String code = normalizeCode(request.code());
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            throw AppException.conflict("Mã giảm giá đã tồn tại: " + code);
        }
        validateCouponRequest(request);

        Coupon coupon = new Coupon();
        applyRequest(coupon, code, request);
        return CouponResponse.from(couponRepository.save(coupon));
    }

    @Transactional
    public CouponResponse updateCoupon(Long id, CouponRequest request) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy mã giảm giá"));

        String code = normalizeCode(request.code());
        if (!coupon.getCode().equalsIgnoreCase(code) && couponRepository.existsByCodeIgnoreCase(code)) {
            throw AppException.conflict("Mã giảm giá đã tồn tại: " + code);
        }
        validateCouponRequest(request);

        applyRequest(coupon, code, request);
        return CouponResponse.from(couponRepository.save(coupon));
    }

    @Transactional
    public void deleteCoupon(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy mã giảm giá"));
        couponRepository.delete(coupon);
    }

    private void validateCouponRequest(CouponRequest request) {
        if (request.discountType() == DiscountType.PERCENTAGE
                && request.discountValue().compareTo(ONE_HUNDRED) > 0) {
            throw AppException.badRequest("Phần trăm giảm giá không được vượt quá 100%");
        }
        if (request.validFrom() != null && request.validTo() != null
                && request.validTo().isBefore(request.validFrom())) {
            throw AppException.badRequest("Thời gian kết thúc phải sau thời gian bắt đầu");
        }
    }

    private void applyRequest(Coupon coupon, String code, CouponRequest request) {
        coupon.setCode(code);
        coupon.setDescription(request.description());
        coupon.setDiscountType(request.discountType());
        coupon.setDiscountValue(scaleVnd(request.discountValue()));
        coupon.setMinOrderAmount(request.minOrderAmount() != null ? scaleVnd(request.minOrderAmount()) : BigDecimal.ZERO);
        coupon.setMaxDiscountAmount(request.maxDiscountAmount() != null ? scaleVnd(request.maxDiscountAmount()) : null);
        coupon.setUsageLimit(request.usageLimit());
        coupon.setValidFrom(request.validFrom());
        coupon.setValidTo(request.validTo());
        if (request.active() != null) {
            coupon.setActive(request.active());
        }
    }

    private String checkEligibility(Coupon coupon, BigDecimal orderAmount) {
        if (!coupon.isActive()) {
            return "Mã giảm giá hiện không còn hoạt động";
        }
        Instant now = Instant.now();
        if (coupon.getValidFrom() != null && now.isBefore(coupon.getValidFrom())) {
            return "Mã giảm giá chưa đến thời gian áp dụng";
        }
        if (coupon.getValidTo() != null && now.isAfter(coupon.getValidTo())) {
            return "Mã giảm giá đã hết hạn";
        }
        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            return "Mã giảm giá đã hết lượt sử dụng";
        }
        BigDecimal minAmount = coupon.getMinOrderAmount() != null ? coupon.getMinOrderAmount() : BigDecimal.ZERO;
        if (orderAmount.compareTo(minAmount) < 0) {
            return "Đơn hàng chưa đạt giá trị tối thiểu " + minAmount.toPlainString() + "đ để áp dụng mã giảm giá";
        }
        return null;
    }

    private BigDecimal calculateDiscount(Coupon coupon, BigDecimal orderAmount) {
        BigDecimal discount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = orderAmount.multiply(coupon.getDiscountValue())
                    .divide(ONE_HUNDRED, 0, RoundingMode.HALF_UP);
            if (coupon.getMaxDiscountAmount() != null
                    && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                discount = coupon.getMaxDiscountAmount();
            }
        } else {
            discount = scaleVnd(coupon.getDiscountValue());
        }
        if (discount.compareTo(orderAmount) > 0) {
            discount = orderAmount;
        }
        return discount.max(BigDecimal.ZERO).setScale(0, RoundingMode.HALF_UP);
    }

    private String normalizeCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw AppException.badRequest("Mã giảm giá không được để trống");
        }
        return rawCode.trim().toUpperCase(Locale.ROOT);
    }

    private BigDecimal scaleVnd(BigDecimal amount) {
        if (amount == null) {
            return BigDecimal.ZERO;
        }
        return amount.setScale(0, RoundingMode.HALF_UP);
    }
}
