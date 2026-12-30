import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, FALLBACK_IMAGE, formatVnd } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';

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

  const handleAddToCart = async () => {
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
      setMessage(`Đã thêm ${quantity} × "${selectedVariant.variantName}" vào giỏ hàng!`);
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
  const displayImage = selectedVariant?.imageUrl || product?.thumbnailUrl || FALLBACK_IMAGE;
  const availableStock = selectedVariant?.availableStock ?? 0;

  return (
    <div>
      <div style={{ marginBottom: 16 }}>
        <Link to="/" style={{ color: 'var(--primary)', fontWeight: 600 }}>
          ← Quay lại danh sách sản phẩm
        </Link>
      </div>

      <div className="card detail-grid">
        <div>
          <div className="product-thumb-wrap" style={{ borderRadius: 12 }}>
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
        </div>

        <div>
          <div className="product-meta" style={{ marginBottom: 10 }}>
            {product.categoryName && <span className="badge badge-primary">{product.categoryName}</span>}
            {product.brandName && <span className="badge badge-muted">{product.brandName}</span>}
          </div>

          <h1 style={{ margin: '0 0 10px', fontSize: '1.6rem' }}>{product.name}</h1>

          <div style={{ fontSize: '1.5rem', fontWeight: 800, color: 'var(--primary)', marginBottom: 14 }}>
            {formatVnd(selectedVariant?.price ?? product.basePrice)}
          </div>

          <p style={{ color: 'var(--text-muted)', marginTop: 0 }}>
            {product.description || 'Sản phẩm chính hãng được phân phối bởi Shop Mini.'}
          </p>

          <div>
            <div className="form-label">Chọn phiên bản / biến thể</div>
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
                    <div style={{ fontWeight: 700 }}>{variant.variantName}</div>
                    <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                      SKU: {variant.sku} · {formatVnd(variant.price)}
                    </div>
                    <div style={{ marginTop: 4 }}>
                      {variant.availableStock > 0 ? (
                        <span className="badge badge-success">
                          Còn {variant.availableStock} sản phẩm
                        </span>
                      ) : (
                        <span className="badge badge-danger">Hết hàng</span>
                      )}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 18, flexWrap: 'wrap' }}>
            <div>
              <div className="form-label" style={{ marginBottom: 6 }}>
                Số lượng
              </div>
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
            </div>

            <div style={{ alignSelf: 'flex-end' }}>
              <button
                type="button"
                className="btn btn-primary"
                disabled={submitting || !selectedVariant || availableStock <= 0}
                onClick={handleAddToCart}
              >
                {submitting
                  ? 'Đang thêm...'
                  : availableStock <= 0
                    ? 'Hết hàng'
                    : 'Thêm vào giỏ hàng'}
              </button>
            </div>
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
