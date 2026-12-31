import React from 'react';
import { Link } from 'react-router-dom';
import { FALLBACK_IMAGE, formatVnd } from '../api/client';
import { useAuth } from '../context/AuthContext';

const SAFE_IPHONE_IMG =
  'https://images.unsplash.com/photo-1592750475338-74b7b21085ab?auto=format&fit=crop&w=800&q=80';

export function resolveProductImage(url) {
  if (!url) return FALLBACK_IMAGE;
  if (url.includes('photo-1695048133142-1a20484d2569')) {
    return SAFE_IPHONE_IMG;
  }
  return url;
}

export function getSuggestedCouponPrice(rawPrice, availableCoupons = []) {
  const basePrice = Number(rawPrice || 0);
  if (!basePrice || !Array.isArray(availableCoupons) || availableCoupons.length === 0) {
    return null;
  }

  let best = null;
  for (const coupon of availableCoupons) {
    if (!coupon || coupon.active === false) continue;
    const minOrder = Number(coupon.minOrderAmount || 0);
    if (basePrice < minOrder) continue;

    let discountAmount = 0;
    const val = Number(coupon.discountValue || 0);
    if (coupon.discountType === 'PERCENTAGE') {
      discountAmount = Math.round((basePrice * val) / 100);
      if (coupon.maxDiscountAmount != null && Number(coupon.maxDiscountAmount) > 0) {
        discountAmount = Math.min(discountAmount, Number(coupon.maxDiscountAmount));
      }
    } else if (coupon.discountType === 'FIXED') {
      discountAmount = Math.min(val, basePrice);
    }

    if (discountAmount > 0 && (!best || discountAmount > best.discountAmount)) {
      const suggestedPrice = Math.max(0, basePrice - discountAmount);
      const percentSaved = Math.round((discountAmount / basePrice) * 100);
      best = {
        code: coupon.code,
        discountAmount,
        suggestedPrice,
        percentSaved,
      };
    }
  }
  return best;
}

export default function ProductCard({ product, hotSale = null }) {
  const { availableCoupons } = useAuth();
  const basePrice = Number(product?.basePrice || 0);
  const suggestion = getSuggestedCouponPrice(basePrice, availableCoupons);
  const reviewCount = Number(product?.reviewCount || 0);
  const avgRating = Number(product?.averageRating || 0);

  const isHotSaleActive = Boolean(hotSale?.isActive && hotSale?.discountPercent > 0);
  const isHotSaleUpcoming = Boolean(hotSale && !hotSale.isActive && hotSale.discountPercent > 0);

  return (
    <Link to={`/products/${product.id}`} className="product-card">
      <div className="product-badges-top">
        {isHotSaleActive ? (
          <span className="discount-ribbon">🔥 Hot Sale -{hotSale.discountPercent}%</span>
        ) : isHotSaleUpcoming ? (
          <span className="discount-ribbon" style={{ background: '#0f172a' }}>
            ⏰ Sắp giảm -{hotSale.discountPercent}%
          </span>
        ) : suggestion ? (
          <span className="discount-ribbon">
            {suggestion.percentSaved >= 1 ? `Giảm ${suggestion.percentSaved}%` : `Mã ${suggestion.code}`}
          </span>
        ) : (
          <span />
        )}
        <span className="installment-pill">Trả góp 0%</span>
      </div>

      <div className="product-thumb-wrap">
        <img
          src={resolveProductImage(product.thumbnailUrl)}
          alt={product.name}
          className="product-thumb"
          loading="lazy"
          onError={(e) => {
            e.currentTarget.onerror = null;
            e.currentTarget.src = FALLBACK_IMAGE;
          }}
        />
      </div>

      <div className="product-body">
        <div className="product-meta">
          {product.categoryName && <span className="badge badge-muted">{product.categoryName}</span>}
          {product.brandName && <span className="badge badge-primary">{product.brandName}</span>}
        </div>

        <h3 className="product-name">{product.name}</h3>

        {isHotSaleActive ? (
          <>
            <div className="product-price-row">
              <span className="product-price">{formatVnd(hotSale.hotSalePrice)}</span>
              <span className="product-price-old">{formatVnd(basePrice)}</span>
            </div>
            <span className="member-price-pill">
              Giá Hot Sale cuối tuần (đến 23:59 CN)
            </span>
          </>
        ) : suggestion ? (
          <>
            <div className="product-price-row">
              <span className="product-price">{formatVnd(suggestion.suggestedPrice)}</span>
              <span className="product-price-old">{formatVnd(basePrice)}</span>
            </div>
            <span className="member-price-pill">
              Gợi ý mã {suggestion.code} (−{formatVnd(suggestion.discountAmount)})
            </span>
          </>
        ) : (
          <>
            <div className="product-price-row">
              <span className="product-price">{formatVnd(basePrice)}</span>
            </div>
            {isHotSaleUpcoming && (
              <span className="member-price-pill">
                Mở sale 23:59 T6: còn {formatVnd(hotSale.hotSalePrice)}
              </span>
            )}
          </>
        )}

        <div className="product-card-footer">
          <span className="fast-ship-pill">⚡ 2 Giờ</span>
          {reviewCount > 0 ? (
            <span className="rating-pill">
              <span className="rating-star">★</span> {avgRating.toFixed(1)}{' '}
              <span style={{ fontWeight: 500, color: 'var(--text-muted)' }}>({reviewCount})</span>
            </span>
          ) : (
            <span style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>
              Chưa có đánh giá
            </span>
          )}
        </div>
      </div>
    </Link>
  );
}
