import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, FALLBACK_IMAGE, formatVnd } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { getSuggestedCouponPrice, resolveProductImage } from '../components/ProductCard';
import ProductReviews from '../components/ProductReviews';

const COMMITMENT_ICONS = ['✓', '🛡', '📦', '🧾'];

export default function ProductDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user, availableCoupons } = useAuth();
  const { addItem } = useCart();

  const [product, setProduct] = useState(null);
  const [selectedVariant, setSelectedVariant] = useState(null);
  const [quantity, setQuantity] = useState(1);
  const [stageMode, setStageMode] = useState('photo'); // 'photo' | 'highlights'
  const [activeImageIdx, setActiveImageIdx] = useState(0);
  const [specsModalOpen, setSpecsModalOpen] = useState(false);
  const [reviewStats, setReviewStats] = useState({ averageRating: 0, totalReviews: 0 });
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    setError('');
    setStageMode('photo');
    setActiveImageIdx(0);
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

  const scrollToSection = (sectionId) => {
    const el = document.getElementById(sectionId);
    if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' });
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
  const galleryImages = (() => {
    const urls = [];
    const pushUnique = (raw) => {
      if (!raw || !raw.trim()) return;
      const resolved = resolveProductImage(raw.trim());
      if (!urls.includes(resolved)) urls.push(resolved);
    };
    pushUnique(product?.thumbnailUrl);
    (product?.imageUrls || []).forEach(pushUnique);
    activeVariants.forEach((v) => pushUnique(v.imageUrl));
    if (urls.length === 0) urls.push(FALLBACK_IMAGE);
    return urls;
  })();

  const safeImageIdx = Math.min(activeImageIdx, galleryImages.length - 1);
  const displayImage = galleryImages[safeImageIdx] || FALLBACK_IMAGE;
  const availableStock = selectedVariant?.availableStock ?? 0;
  const activePrice = Number(selectedVariant?.price ?? product.basePrice ?? 0);
  const suggestion = getSuggestedCouponPrice(activePrice, availableCoupons);
  const displayPrice = suggestion ? suggestion.suggestedPrice : activePrice;
  const monthlyInstallment = Math.round(displayPrice / 6 / 1000) * 1000;

  const specifications = product.specifications || [];
  const commitments =
    product.commitments && product.commitments.length > 0
      ? product.commitments
      : [
          'Máy mới 100%, nguyên hộp chính hãng đầy đủ phụ kiện.',
          '1 ĐỔI 1 trong 30 ngày nếu có lỗi từ nhà sản xuất. Bảo hành 12 tháng.',
          'Giao hàng nhanh 2 giờ nội thành, kiểm tra trước khi thanh toán.',
          'Giá đã bao gồm VAT, hỗ trợ xuất hóa đơn điện tử.',
        ];
  const highlights =
    product.highlights && product.highlights.length > 0
      ? product.highlights
      : [product.description || 'Sản phẩm chính hãng được phân phối trực tiếp bởi Shop Mini.'];
  const promotions =
    product.promotions && product.promotions.length > 0
      ? product.promotions
      : [
          'Nhập mã SHOPMINI10 giảm ngay 10% (tối đa 500.000 ₫ cho đơn từ 500.000 ₫).',
          'Nhập mã GIAM50K giảm trực tiếp 50.000 ₫ cho đơn từ 300.000 ₫.',
          'Miễn phí giao hàng nhanh 2 giờ · Hỗ trợ thanh toán COD hoặc Online.',
        ];

  const inlineSpecs = specifications.slice(0, 7);

  return (
    <div>
      <nav className="breadcrumb" aria-label="Breadcrumb">
        <Link to="/">Trang chủ</Link>
        <span>›</span>
        {product.categoryName && (
          <>
            <Link to={`/?categoryId=${product.categoryId}`}>{product.categoryName}</Link>
            <span>›</span>
          </>
        )}
        <span style={{ color: 'var(--text)', fontWeight: 600 }}>{product.name}</span>
      </nav>

      {/* Title & quick jump bar */}
      <div className="pdp-header">
        <div>
          <h1 className="pdp-title">{product.name}</h1>
          <div className="pdp-quick-links" style={{ marginTop: 6 }}>
            <button
              type="button"
              className="pdp-quick-link"
              onClick={() => scrollToSection('pdp-reviews')}
              style={{ display: 'inline-flex', alignItems: 'center', gap: 4, color: 'var(--text-secondary)' }}
            >
              {reviewStats.totalReviews > 0 ? (
                <>
                  <span className="rating-star">★</span>{' '}
                  <strong>{reviewStats.averageRating.toFixed(1)}</strong>{' '}
                  ({reviewStats.totalReviews} đánh giá)
                </>
              ) : (
                <span style={{ color: 'var(--text-muted)' }}>Chưa có đánh giá</span>
              )}
            </button>
            <span>|</span>
            <button
              type="button"
              className="pdp-quick-link"
              onClick={() => setStageMode('highlights')}
            >
              ★ Tính năng nổi bật
            </button>
            <span>|</span>
            <button
              type="button"
              className="pdp-quick-link"
              onClick={() => scrollToSection('pdp-commitments')}
            >
              Cam kết sản phẩm
            </button>
            {specifications.length > 0 && (
              <>
                <span>|</span>
                <button
                  type="button"
                  className="pdp-quick-link"
                  onClick={() => scrollToSection('pdp-specs')}
                >
                  Thông số kỹ thuật
                </button>
              </>
            )}
            <span>|</span>
            <button
              type="button"
              className="pdp-quick-link"
              onClick={() => scrollToSection('pdp-reviews')}
            >
              Đánh giá
            </button>
          </div>
        </div>
        <div className="product-meta">
          {suggestion && (
            <span className="discount-ribbon">
              {suggestion.percentSaved >= 1 ? `Giảm ${suggestion.percentSaved}%` : `Mã ${suggestion.code}`}
            </span>
          )}
          <span className="installment-pill">Trả góp 0%</span>
          {product.brandName && <span className="badge badge-muted">{product.brandName}</span>}
        </div>
      </div>

      {/* Main 2-column PDP grid */}
      <div className="pdp-grid">
        {/* LEFT COLUMN: Gallery + Cam kết sản phẩm + Thông số kỹ thuật */}
        <div className="pdp-left-col">
          <div className="pdp-gallery-card">
            <div className="pdp-stage">
              {stageMode === 'highlights' ? (
                <div className="pdp-highlights-stage">
                  <div className="pdp-highlights-thumb">
                    <img
                      src={displayImage}
                      alt={product.name}
                      onError={(e) => {
                        e.currentTarget.onerror = null;
                        e.currentTarget.src = FALLBACK_IMAGE;
                      }}
                    />
                  </div>
                  <div>
                    <h3 className="pdp-highlights-title">★ TÍNH NĂNG NỔI BẬT</h3>
                    <ul className="pdp-highlights-list">
                      {highlights.map((item, idx) => (
                        <li key={idx}>{item}</li>
                      ))}
                    </ul>
                  </div>
                </div>
              ) : (
                <>
                  <img
                    src={displayImage}
                    alt={`${product.name} - ảnh ${safeImageIdx + 1}`}
                    onError={(e) => {
                      e.currentTarget.onerror = null;
                      e.currentTarget.src = FALLBACK_IMAGE;
                    }}
                  />
                  {galleryImages.length > 1 && (
                    <>
                      <button
                        type="button"
                        className="pdp-nav-btn pdp-nav-prev"
                        aria-label="Ảnh trước"
                        onClick={() =>
                          setActiveImageIdx((prev) =>
                            prev === 0 ? galleryImages.length - 1 : prev - 1
                          )
                        }
                      >
                        ‹
                      </button>
                      <button
                        type="button"
                        className="pdp-nav-btn pdp-nav-next"
                        aria-label="Ảnh tiếp theo"
                        onClick={() =>
                          setActiveImageIdx((prev) => (prev + 1) % galleryImages.length)
                        }
                      >
                        ›
                      </button>
                      <span className="pdp-img-counter">
                        {safeImageIdx + 1} / {galleryImages.length}
                      </span>
                    </>
                  )}
                </>
              )}
            </div>

            <div className="pdp-thumb-strip">
              <button
                type="button"
                className={`pdp-thumb-btn${stageMode === 'highlights' ? ' active' : ''}`}
                onClick={() => setStageMode('highlights')}
              >
                ★ Tính năng nổi bật
              </button>
              {galleryImages.map((imgUrl, idx) => (
                <button
                  key={`${imgUrl}-${idx}`}
                  type="button"
                  className={`pdp-thumb-img-btn${stageMode === 'photo' && safeImageIdx === idx ? ' active' : ''}`}
                  onClick={() => {
                    setStageMode('photo');
                    setActiveImageIdx(idx);
                  }}
                  title={`Xem ảnh ${idx + 1}`}
                >
                  <img
                    src={imgUrl}
                    alt={`Thumbnail ${idx + 1}`}
                    onError={(e) => {
                      e.currentTarget.onerror = null;
                      e.currentTarget.src = FALLBACK_IMAGE;
                    }}
                  />
                </button>
              ))}
            </div>
          </div>

          {/* Cam kết sản phẩm (2x2 grid) */}
          <section id="pdp-commitments" className="pdp-section-card">
            <div className="pdp-section-head">
              <h2>Cam kết sản phẩm</h2>
              <span className="badge badge-primary">Chính hãng 100%</span>
            </div>
            <div className="commitments-grid">
              {commitments.map((text, idx) => (
                <div key={idx} className="commitment-item">
                  <span className="commitment-icon">
                    {COMMITMENT_ICONS[idx % COMMITMENT_ICONS.length]}
                  </span>
                  <span>{text}</span>
                </div>
              ))}
            </div>
          </section>

          {/* Thông số kỹ thuật */}
          <section id="pdp-specs" className="pdp-section-card">
            <div className="pdp-section-head">
              <h2>Thông số kỹ thuật</h2>
              {specifications.length > 0 && (
                <button
                  type="button"
                  className="pdp-quick-link"
                  onClick={() => setSpecsModalOpen(true)}
                >
                  Xem tất cả ({specifications.length}) ›
                </button>
              )}
            </div>

            {specifications.length === 0 ? (
              <p style={{ margin: 0, fontSize: '0.88rem', color: 'var(--text-muted)' }}>
                Thông số kỹ thuật chi tiết đang được cập nhật.
              </p>
            ) : (
              <div className="specs-table-wrap">
                <table className="specs-table">
                  <tbody>
                    {inlineSpecs.map((spec, idx) => (
                      <tr key={idx}>
                        <td className="specs-label">{spec.label}</td>
                        <td className="specs-value">{spec.value}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>

          {/* Mô tả sản phẩm */}
          {product.description && (
            <section className="pdp-section-card">
              <div className="pdp-section-head">
                <h2>Mô tả chi tiết</h2>
              </div>
              <p style={{ margin: 0, color: 'var(--text-secondary)', lineHeight: 1.65 }}>
                {product.description}
              </p>
            </section>
          )}
        </div>

        {/* RIGHT COLUMN: Split Price + Variants + Promotions + Buy CTAs */}
        <div className="pdp-right-col">
          <div className="pdp-section-card">
            <div className="pdp-price-card" style={{ marginBottom: 18 }}>
              <div>
                <div style={{ fontSize: '0.76rem', color: 'var(--text-muted)', fontWeight: 600 }}>
                  {suggestion ? `Giá gợi ý với mã ${suggestion.code}` : 'Giá bán tại Shop Mini'}
                </div>
                <div className="pdp-price-main">{formatVnd(displayPrice)}</div>
                {suggestion && (
                  <>
                    <div className="product-price-old" style={{ fontSize: '0.92rem', marginTop: 2 }}>
                      {formatVnd(activePrice)}
                    </div>
                    <div style={{ fontSize: '0.74rem', color: 'var(--purple)', fontWeight: 700, marginTop: 3 }}>
                      Tiết kiệm {formatVnd(suggestion.discountAmount)} khi áp mã ở bước thanh toán
                    </div>
                  </>
                )}
              </div>
              <div className="pdp-price-divider">Hoặc</div>
              <div>
                <div style={{ fontSize: '0.76rem', color: 'var(--text-muted)', fontWeight: 600 }}>
                  Trả góp 0% chỉ từ
                </div>
                <div className="pdp-installment-price">{formatVnd(monthlyInstallment)}/tháng</div>
                <div style={{ fontSize: '0.74rem', color: 'var(--primary)', fontWeight: 600 }}>
                  Kỳ hạn 6 tháng · Lãi suất 0%
                </div>
              </div>
            </div>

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
                        if (variant.imageUrl) {
                          const targetIdx = galleryImages.indexOf(
                            resolveProductImage(variant.imageUrl)
                          );
                          if (targetIdx >= 0) {
                            setStageMode('photo');
                            setActiveImageIdx(targetIdx);
                          }
                        }
                      }}
                    >
                      {isSelected && <span className="variant-check-badge">✓</span>}
                      <div style={{ fontWeight: 800, fontSize: '0.88rem', paddingRight: 18 }}>
                        {variant.variantName}
                      </div>
                      <div style={{ fontSize: '0.86rem', fontWeight: 800, color: 'var(--primary)', marginTop: 2 }}>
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
              <div className="detail-promo-header">🎁 Khuyến mãi đi kèm</div>
              <ul className="promo-numbered-list">
                {promotions.map((promo, idx) => (
                  <li key={idx} className="promo-numbered-item">
                    <span className="promo-num-badge">{idx + 1}</span>
                    <span>{promo}</span>
                  </li>
                ))}
              </ul>
            </div>

            <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 14, flexWrap: 'wrap' }}>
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
                style={{ flex: 1, minWidth: 165, flexDirection: 'column', gap: 2, padding: '10px 16px' }}
                disabled={submitting || !selectedVariant || availableStock <= 0}
                onClick={() => handleAddToCart(true)}
              >
                <span style={{ fontSize: '0.98rem', fontWeight: 900 }}>
                  {availableStock <= 0 ? 'HẾT HÀNG' : 'MUA NGAY'}
                </span>
                {availableStock > 0 && (
                  <span style={{ fontSize: '0.72rem', fontWeight: 500, opacity: 0.92 }}>
                    Giao nhanh 2 giờ · COD hoặc Online
                  </span>
                )}
              </button>

              <button
                type="button"
                className="btn btn-outline-primary"
                style={{ padding: '14px 16px' }}
                disabled={submitting || !selectedVariant || availableStock <= 0}
                onClick={() => handleAddToCart(false)}
              >
                {submitting ? 'Đang thêm...' : '+ Thêm vào giỏ'}
              </button>
            </div>

            {message && (
              <div className="alert alert-success" style={{ marginBottom: 0 }}>
                {message}{' '}
                <Link to="/cart" style={{ textDecoration: 'underline', fontWeight: 700 }}>
                  Xem giỏ hàng
                </Link>
              </div>
            )}
            {error && (
              <div className="alert alert-error" style={{ marginBottom: 0 }}>
                {error}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Đánh giá & nhận xét sản phẩm */}
      <ProductReviews product={product} onSummaryLoaded={setReviewStats} />

      {/* Modal Xem tất cả Thông số kỹ thuật */}
      {specsModalOpen && (
        <div className="modal-backdrop" onClick={() => setSpecsModalOpen(false)}>
          <div
            className="modal-card"
            style={{ maxWidth: 640, maxHeight: '85vh', overflowY: 'auto' }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="section-header" style={{ marginBottom: 14 }}>
              <h2 style={{ fontSize: '1.15rem' }}>Thông số kỹ thuật — {product.name}</h2>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => setSpecsModalOpen(false)}
              >
                Đóng ✕
              </button>
            </div>
            <div className="specs-table-wrap">
              <table className="specs-table">
                <tbody>
                  {specifications.map((spec, idx) => (
                    <tr key={idx}>
                      <td className="specs-label">{spec.label}</td>
                      <td className="specs-value">{spec.value}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
