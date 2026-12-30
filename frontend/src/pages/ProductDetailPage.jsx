import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, FALLBACK_IMAGE, formatVnd } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { getDisplayDiscount, resolveProductImage } from '../components/ProductCard';

export default function ProductDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const { addItem } = useCart();

  const [product, setProduct] = useState(null);
  const [selectedVariant, setSelectedVariant] = useState(null);
  const [quantity, setQuantity] = useState(1);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    setError('');
    api
      .get(`/api/v1/products/${id}`, { skipAuth: true })
      .then(({ data }) => {
        setProduct(data);
        const variants = (data?.variants || []).filter((v) => v.active !== false);
        setSelectedVariant(variants[0] || null);
      })
      .catch((err) => setError(err.message || 'Không tìm thấy sản phẩm'))
      .finally(() => setLoading(false));
  }, [id]);

  const handleAddToCart = async (goToCheckout = false) => {
    if (!user) {
      navigate('/login');
      return;
    }
    if (!selectedVariant) return;
    setSubmitting(true);
    setMessage('');
    setError('');
    try {
      await addItem(selectedVariant.id, quantity);
      if (goToCheckout) {
        navigate('/checkout');
      } else {
        setMessage(`Đã thêm ${quantity} × "${selectedVariant.variantName}" vào giỏ hàng!`);
      }
    } catch (err) {
      setError(err.message || 'Không thể thêm vào giỏ hàng');
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return <div className="empty-state">Đang tải chi tiết sản phẩm...</div>;
  }

  if (error && !product) {
    return (
      <div className="card">
        <div className="alert alert-error">{error}</div>
        <Link to="/" className="btn btn-secondary">
          Quay lại trang chủ
        </Link>
      </div>
    );
  }

  const activeVariants = (product?.variants || []).filter((v) => v.active !== false);
  const displayImage = resolveProductImage(selectedVariant?.imageUrl || product?.thumbnailUrl);
  const availableStock = selectedVariant?.availableStock ?? 0;
  const activePrice = selectedVariant?.price ?? product.basePrice;
  const { percent, originalPrice } = getDisplayDiscount({ id: product.id, basePrice: activePrice });

  return (
    <div>
      <nav className="breadcrumb" aria-label="Breadcrumb">
        <Link to="/">Trang chủ</Link>
        <span>›</span>
        {product.categoryName && (
          <>
            <span>{product.categoryName}</span>
            <span>›</span>
          </>
        )}
        <span style={{ color: 'var(--text)', fontWeight: 600 }}>{product.name}</span>
      </nav>

      <div className="card detail-grid">
        <div>
          <div className="product-thumb-wrap" style={{ borderRadius: 12, border: '1px solid var(--border)' }}>
            <img
              src={displayImage}
              alt={product.name}
              className="product-thumb"
              onError={(e) => {
                e.currentTarget.onerror = null;
                e.currentTarget.src = FALLBACK_IMAGE;
              }}
            />
          </div>

          <div
            style={{
              marginTop: 14,
              padding: 12,
              borderRadius: 10,
              background: 'var(--surface-alt)',
              fontSize: '0.82rem',
              color: 'var(--text-secondary)',
              display: 'grid',
              gap: 6,
            }}
          >
            <div>✓ Máy mới 100%, nguyên hộp chính hãng {product.brandName || 'Shop Mini'}.</div>
            <div>✓ 1 đổi 1 trong 30 ngày nếu có lỗi phần cứng từ nhà sản xuất.</div>
            <div>✓ Giá sản phẩm đã bao gồm thuế VAT, hỗ trợ xuất hóa đơn điện tử.</div>
          </div>
        </div>

        <div>
          <div className="product-meta" style={{ marginBottom: 10 }}>
            <span className="discount-ribbon">Giảm {percent}%</span>
            <span className="installment-pill">Trả góp 0%</span>
            {product.brandName && <span className="badge badge-muted">{product.brandName}</span>}
          </div>

          <h1 style={{ margin: '0 0 10px', fontSize: '1.55rem', lineHeight: 1.3 }}>{product.name}</h1>

          <div className="product-price-row" style={{ marginBottom: 14 }}>
            <span style={{ fontSize: '1.65rem', fontWeight: 900, color: 'var(--primary)' }}>
              {formatVnd(activePrice)}
            </span>
            {originalPrice > Number(activePrice || 0) && (
              <span className="product-price-old" style={{ fontSize: '1rem' }}>
                {formatVnd(originalPrice)}
              </span>
            )}
          </div>

          <p style={{ color: 'var(--text-secondary)', marginTop: 0, fontSize: '0.92rem' }}>
            {product.description || 'Sản phẩm chính hãng được phân phối bởi Shop Mini.'}
          </p>

          <div>
            <div className="form-label">Chọn phiên bản / cấu hình</div>
            <div className="variant-list">
              {activeVariants.map((variant) => {
                const isSelected = selectedVariant?.id === variant.id;
                return (
                  <button
                    key={variant.id}
                    type="button"
                    className={`variant-btn${isSelected ? ' selected' : ''}`}
                    onClick={() => {
                      setSelectedVariant(variant);
                      setQuantity(1);
                      setMessage('');
                      setError('');
                    }}
                  >
                    <div style={{ fontWeight: 800, fontSize: '0.88rem' }}>{variant.variantName}</div>
                    <div style={{ fontSize: '0.85rem', fontWeight: 700, color: 'var(--primary)', marginTop: 2 }}>
                      {formatVnd(variant.price)}
                    </div>
                    <div style={{ fontSize: '0.74rem', color: 'var(--text-muted)', marginTop: 2 }}>
                      SKU: {variant.sku}
                    </div>
                    <div style={{ marginTop: 5 }}>
                      {variant.availableStock > 0 ? (
                        <span className="badge badge-success">Còn {variant.availableStock} sp</span>
                      ) : (
                        <span className="badge badge-danger">Hết hàng</span>
                      )}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="detail-promo-box">
            <div className="detail-promo-header">🎁 Khuyến mãi đặc biệt tại Shop Mini</div>
            <ul className="detail-promo-list">
              <li>
                Nhập mã <strong>SHOPMINI10</strong> giảm ngay 10% (tối đa 500.000 ₫ cho đơn từ 500.000 ₫).
              </li>
              <li>
                Nhập mã <strong>GIAM50K</strong> giảm trực tiếp 50.000 ₫ cho đơn từ 300.000 ₫.
              </li>
              <li>Miễn phí giao hàng nhanh 2 giờ · Hỗ trợ thanh toán COD hoặc Online tiện lợi.</li>
            </ul>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 16, flexWrap: 'wrap' }}>
            <div className="qty-control">
              <button
                type="button"
                onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                disabled={quantity <= 1}
              >
                −
              </button>
              <span>{quantity}</span>
              <button
                type="button"
                onClick={() => setQuantity((q) => Math.min(Math.max(1, availableStock), q + 1))}
                disabled={quantity >= availableStock}
              >
                +
              </button>
            </div>

            <button
              type="button"
              className="btn btn-primary"
              style={{ flex: 1, minWidth: 160, padding: '12px 20px' }}
              disabled={submitting || !selectedVariant || availableStock <= 0}
              onClick={() => handleAddToCart(true)}
            >
              {availableStock <= 0 ? 'Hết hàng' : 'MUA NGAY'}
            </button>

            <button
              type="button"
              className="btn btn-outline-primary"
              style={{ padding: '12px 18px' }}
              disabled={submitting || !selectedVariant || availableStock <= 0}
              onClick={() => handleAddToCart(false)}
            >
              {submitting ? 'Đang thêm...' : '+ Thêm vào giỏ'}
            </button>
          </div>

          {message && (
            <div className="alert alert-success">
              {message}{' '}
              <Link to="/cart" style={{ textDecoration: 'underline', fontWeight: 700 }}>
                Xem giỏ hàng
              </Link>
            </div>
          )}
          {error && <div className="alert alert-error">{error}</div>}
        </div>
      </div>
    </div>
  );
}
