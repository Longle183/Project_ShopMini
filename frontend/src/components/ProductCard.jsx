import React from 'react';
import { Link } from 'react-router-dom';
import { FALLBACK_IMAGE, formatVnd } from '../api/client';

const SAFE_IPHONE_IMG =
  'https://images.unsplash.com/photo-1592750475338-74b7b21085ab?auto=format&fit=crop&w=800&q=80';

export function resolveProductImage(url) {
  if (!url) return FALLBACK_IMAGE;
  if (url.includes('photo-1695048133142-1a20484d2569')) {
    return SAFE_IPHONE_IMG;
  }
  return url;
}

export function getDisplayDiscount(product) {
  const id = Number(product?.id || 1);
  const percents = [12, 15, 18, 10, 20, 14, 16, 11, 19];
  const percent = percents[id % percents.length];
  const price = Number(product?.basePrice || 0);
  const originalPrice = Math.round((price / (1 - percent / 100)) / 10000) * 10000;
  return { percent, originalPrice };
}

export default function ProductCard({ product }) {
  const { percent, originalPrice } = getDisplayDiscount(product);
  const rating = (4.7 + ((Number(product.id || 1) % 3) * 0.1)).toFixed(1);

  return (
    <Link to={`/products/${product.id}`} className="product-card">
      <div className="product-badges-top">
        <span className="discount-ribbon">Giảm {percent}%</span>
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

        <div className="product-price-row">
          <span className="product-price">{formatVnd(product.basePrice)}</span>
          {originalPrice > Number(product.basePrice || 0) && (
            <span className="product-price-old">{formatVnd(originalPrice)}</span>
          )}
        </div>

        <span className="member-price-pill">Thành viên giảm thêm đến 10%</span>

        <div className="product-promo-snippet">
          Nhập <strong>SHOPMINI10</strong> hoặc <strong>GIAM50K</strong> khi thanh toán để nhận ưu đãi.
        </div>

        <div className="product-card-footer">
          <span className="fast-ship-pill">⚡ 2 Giờ</span>
          <span className="rating-pill">
            <span className="rating-star">★</span> {rating}
          </span>
        </div>
      </div>
    </Link>
  );
}
