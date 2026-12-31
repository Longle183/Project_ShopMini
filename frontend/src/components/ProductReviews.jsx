import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, FALLBACK_IMAGE, formatDateTime } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { resolveProductImage } from './ProductCard';

const SENTIMENT_LABELS = {
  1: 'Rất tệ',
  2: 'Tệ',
  3: 'Bình thường',
  4: 'Tốt',
  5: 'Tuyệt vời',
};

const PERF_LABELS = { 1: 'Yếu', 2: 'Trung bình', 3: 'Ổn định', 4: 'Mạnh mẽ', 5: 'Siêu mạnh mẽ' };
const BAT_LABELS = { 1: 'Nhanh hết', 2: 'Trung bình', 3: 'Đủ dùng', 4: 'Bền bỉ', 5: 'Cực khủng' };
const QUAL_LABELS = { 1: 'Kém', 2: 'Tạm ổn', 3: 'Khá tốt', 4: 'Sắc nét', 5: 'Xuất sắc' };

function renderStars(count) {
  const filled = Math.round(Number(count || 0));
  return (
    <span className="review-stars-row" aria-label={`${filled} trên 5 sao`}>
      {[1, 2, 3, 4, 5].map((i) => (
        <span key={i} style={{ color: i <= filled ? '#f59e0b' : '#cbd5e1' }}>
          ★
        </span>
      ))}
    </span>
  );
}

export default function ProductReviews({ product, onSummaryLoaded }) {
  const { user, isAdmin } = useAuth();
  const [summary, setSummary] = useState(null);
  const [ratingFilter, setRatingFilter] = useState(null);
  const [verifiedOnly, setVerifiedOnly] = useState(false);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [replyingId, setReplyingId] = useState(null);
  const [replyText, setReplyText] = useState('');
  const [replySaving, setReplySaving] = useState(false);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const [form, setForm] = useState({
    rating: 5,
    performanceRating: 5,
    batteryRating: 5,
    qualityRating: 5,
    comment: '',
  });

  const loadReviews = useCallback(async () => {
    if (!product?.id) return;
    setLoading(true);
    try {
      const params = new URLSearchParams();
      if (ratingFilter) params.set('rating', String(ratingFilter));
      if (verifiedOnly) params.set('verifiedOnly', 'true');
      const qs = params.toString() ? `?${params.toString()}` : '';
      const { data } = await api.get(`/api/v1/products/${product.id}/reviews${qs}`, { skipAuth: true });
      setSummary(data);
      if (onSummaryLoaded && !ratingFilter && !verifiedOnly) {
        onSummaryLoaded({
          averageRating: data?.averageRating || 0,
          totalReviews: data?.totalReviews || 0,
        });
      }
    } catch {
      // non-blocking
    } finally {
      setLoading(false);
    }
  }, [product?.id, ratingFilter, verifiedOnly, onSummaryLoaded]);

  useEffect(() => {
    loadReviews();
  }, [loadReviews]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (form.comment.trim().length < 10) {
      setError('Vui lòng nhập cảm nhận tối thiểu 10 ký tự.');
      return;
    }
    setSubmitting(true);
    try {
      await api.post(`/api/v1/products/${product.id}/reviews`, {
        rating: form.rating,
        performanceRating: form.performanceRating,
        batteryRating: form.batteryRating,
        qualityRating: form.qualityRating,
        comment: form.comment.trim(),
        reviewerName: user?.fullName || undefined,
      });
      setForm({ rating: 5, performanceRating: 5, batteryRating: 5, qualityRating: 5, comment: '' });
      setModalOpen(false);
      setSuccessMsg('Cảm ơn bạn đã gửi đánh giá sản phẩm!');
      setRatingFilter(null);
      setVerifiedOnly(false);
      await loadReviews();
    } catch (err) {
      setError(err.message || 'Không thể gửi đánh giá');
    } finally {
      setSubmitting(false);
    }
  };

  const handleOpenReply = (rev) => {
    setReplyingId(rev.id);
    setReplyText(rev.adminReply || '');
    setError('');
  };

  const handleSendReply = async (reviewId) => {
    if (!replyText.trim()) return;
    setReplySaving(true);
    setError('');
    try {
      await api.post(`/api/v1/admin/products/reviews/${reviewId}/reply`, {
        reply: replyText.trim(),
      });
      setReplyingId(null);
      setReplyText('');
      setSuccessMsg('Đã gửi phản hồi QTV thành công!');
      await loadReviews();
    } catch (err) {
      setError(err.message || 'Không thể gửi phản hồi QTV');
    } finally {
      setReplySaving(false);
    }
  };

  const handleDeleteReview = async (reviewId) => {
    if (!window.confirm('Bạn có chắc muốn xóa đánh giá này?')) return;
    setError('');
    try {
      await api.delete(`/api/v1/admin/products/reviews/${reviewId}`);
      setSuccessMsg('Đã xóa đánh giá.');
      await loadReviews();
    } catch (err) {
      setError(err.message || 'Không thể xóa đánh giá');
    }
  };

  const total = summary?.totalReviews || 0;
  const avg = summary?.averageRating ? summary.averageRating.toFixed(1) : '0.0';
  const starCounts = summary?.starCounts || { 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 };
  const reviews = summary?.reviews || [];

  return (
    <section id="pdp-reviews" className="review-section-wrap">
      <div className="pdp-section-head" style={{ marginBottom: 12 }}>
        <h2 style={{ margin: 0, fontSize: '1.2rem', fontWeight: 800 }}>
          Đánh giá &amp; nhận xét {product.name}
        </h2>
      </div>

      {successMsg && <div className="alert alert-success">{successMsg}</div>}

      {/* 3-Column Summary Card */}
      <div className="review-summary-card">
        {/* Left: Overall score + Write Review CTA */}
        <div className="review-score-col">
          <div className="review-big-score">
            {avg}
            <span>/5</span>
          </div>
          {renderStars(summary?.averageRating || 0)}
          <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)', marginBottom: 8 }}>
            {total} lượt đánh giá
          </div>
          {user ? (
            <button
              type="button"
              className="btn btn-primary"
              style={{ width: '100%' }}
              onClick={() => {
                setError('');
                setModalOpen(true);
              }}
            >
              Viết đánh giá
            </button>
          ) : (
            <Link to="/login" className="btn btn-primary" style={{ width: '100%' }}>
              Đăng nhập để đánh giá
            </Link>
          )}
        </div>

        {/* Center: 5 -> 1 Star Progress Bars */}
        <div className="review-bars-col">
          {[5, 4, 3, 2, 1].map((star) => {
            const count = Number(starCounts[star] || starCounts[String(star)] || 0);
            const pct = total > 0 ? Math.round((count / total) * 100) : 0;
            return (
              <div key={star} className="review-bar-row">
                <span style={{ fontWeight: 700 }}>
                  {star} <span style={{ color: '#f59e0b' }}>★</span>
                </span>
                <div className="review-bar-track">
                  <div className="review-bar-fill" style={{ width: `${pct}%` }} />
                </div>
                <span style={{ color: 'var(--text-muted)', textAlign: 'right' }}>
                  {count} đánh giá
                </span>
              </div>
            );
          })}
        </div>

        {/* Right: Criteria Scores */}
        <div className="review-criteria-col">
          <div style={{ fontWeight: 800, fontSize: '0.88rem', marginBottom: 2 }}>
            Đánh giá theo trải nghiệm
          </div>
          <div className="review-criteria-row">
            <span>Hiệu năng / Chất liệu</span>
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
              {renderStars(summary?.performanceAvg || 0)}
              <strong>{(summary?.performanceAvg || 0).toFixed(1)}/5</strong>
            </span>
          </div>
          <div className="review-criteria-row">
            <span>Pin / Độ bền</span>
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
              {renderStars(summary?.batteryAvg || 0)}
              <strong>{(summary?.batteryAvg || 0).toFixed(1)}/5</strong>
            </span>
          </div>
          <div className="review-criteria-row">
            <span>Hoàn thiện / Trải nghiệm</span>
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
              {renderStars(summary?.qualityAvg || 0)}
              <strong>{(summary?.qualityAvg || 0).toFixed(1)}/5</strong>
            </span>
          </div>
        </div>
      </div>

      {/* Filter Pills + Review List */}
      <div className="review-list-card">
        <div className="review-filter-bar">
          <span style={{ fontWeight: 700, fontSize: '0.86rem', marginRight: 4 }}>
            Lọc đánh giá theo:
          </span>
          <button
            type="button"
            className={`filter-pill${!ratingFilter && !verifiedOnly ? ' active' : ''}`}
            onClick={() => {
              setRatingFilter(null);
              setVerifiedOnly(false);
            }}
          >
            Tất cả
          </button>
          <button
            type="button"
            className={`filter-pill${verifiedOnly ? ' active' : ''}`}
            onClick={() => setVerifiedOnly((v) => !v)}
          >
            ✓ Đã mua hàng
          </button>
          {[5, 4, 3, 2, 1].map((s) => (
            <button
              key={s}
              type="button"
              className={`filter-pill${ratingFilter === s ? ' active' : ''}`}
              onClick={() => setRatingFilter((cur) => (cur === s ? null : s))}
            >
              {s} sao
            </button>
          ))}
        </div>

        {loading ? (
          <div className="empty-state" style={{ padding: '24px 0' }}>
            Đang tải đánh giá...
          </div>
        ) : reviews.length === 0 ? (
          <div className="empty-state" style={{ padding: '28px 0' }}>
            Chưa có đánh giá nào khớp bộ lọc hiện tại.
          </div>
        ) : (
          <div>
            {reviews.map((rev) => (
              <article key={rev.id} className="review-item">
                <div className="review-author-col">
                  <div className="review-avatar">
                    {(rev.reviewerName || 'K').charAt(0).toUpperCase()}
                  </div>
                  <div>
                    <div style={{ fontWeight: 700, fontSize: '0.9rem' }}>{rev.reviewerName}</div>
                    {rev.verifiedPurchase && (
                      <div className="review-verified-tag">✓ Đã mua tại Shop Mini</div>
                    )}
                  </div>
                </div>

                <div>
                  <div style={{ display: 'flex', alignItems: 'center', flexWrap: 'wrap' }}>
                    {renderStars(rev.rating)}
                    <span className="review-sentiment">
                      {SENTIMENT_LABELS[rev.rating] || 'Tốt'}
                    </span>
                  </div>

                  {(rev.performanceRating || rev.batteryRating || rev.qualityRating) && (
                    <div className="review-exp-tags">
                      {rev.performanceRating && (
                        <span className="review-exp-chip">
                          Hiệu năng: {PERF_LABELS[rev.performanceRating]}
                        </span>
                      )}
                      {rev.batteryRating && (
                        <span className="review-exp-chip">
                          Độ bền/Pin: {BAT_LABELS[rev.batteryRating]}
                        </span>
                      )}
                      {rev.qualityRating && (
                        <span className="review-exp-chip">
                          Trải nghiệm: {QUAL_LABELS[rev.qualityRating]}
                        </span>
                      )}
                    </div>
                  )}

                  <p style={{ margin: '6px 0 8px', fontSize: '0.9rem', color: 'var(--text)' }}>
                    {rev.comment}
                  </p>

                  <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10, flexWrap: 'wrap' }}>
                    <div style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                      🕒 Đánh giá đã đăng vào {formatDateTime(rev.createdAt)}
                    </div>
                    {isAdmin && (
                      <div style={{ display: 'flex', gap: 8 }}>
                        <button
                          type="button"
                          className="pdp-quick-link"
                          style={{ fontSize: '0.78rem' }}
                          onClick={() => handleOpenReply(rev)}
                        >
                          {rev.adminReply ? '✎ Sửa phản hồi QTV' : '💬 Phản hồi (QTV)'}
                        </button>
                        <button
                          type="button"
                          className="pdp-quick-link"
                          style={{ fontSize: '0.78rem', color: 'var(--danger)' }}
                          onClick={() => handleDeleteReview(rev.id)}
                        >
                          Xóa
                        </button>
                      </div>
                    )}
                  </div>

                  {rev.adminReply && replyingId !== rev.id && (
                    <div className="review-reply-box">
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginBottom: 4 }}>
                        <strong style={{ fontSize: '0.84rem' }}>Quản trị viên</strong>
                        <span className="review-qtv-badge">QTV</span>
                        {rev.repliedAt && (
                          <span style={{ fontSize: '0.74rem', color: 'var(--text-muted)' }}>
                            · {formatDateTime(rev.repliedAt)}
                          </span>
                        )}
                      </div>
                      <p style={{ margin: 0, fontSize: '0.86rem', color: 'var(--text-secondary)' }}>
                        {rev.adminReply}
                      </p>
                    </div>
                  )}

                  {isAdmin && replyingId === rev.id && (
                    <div className="review-reply-box" style={{ marginTop: 10 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginBottom: 8 }}>
                        <strong style={{ fontSize: '0.84rem' }}>Phản hồi với tư cách Quản trị viên</strong>
                        <span className="review-qtv-badge">QTV</span>
                      </div>
                      <textarea
                        className="textarea"
                        rows={2}
                        placeholder="Nhập nội dung phản hồi khách hàng..."
                        value={replyText}
                        onChange={(e) => setReplyText(e.target.value)}
                        style={{ marginBottom: 8 }}
                      />
                      <div style={{ display: 'flex', gap: 8 }}>
                        <button
                          type="button"
                          className="btn btn-primary btn-sm"
                          disabled={replySaving || !replyText.trim()}
                          onClick={() => handleSendReply(rev.id)}
                        >
                          {replySaving ? 'Đang gửi...' : 'Gửi phản hồi QTV'}
                        </button>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => {
                            setReplyingId(null);
                            setReplyText('');
                          }}
                        >
                          Hủy
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              </article>
            ))}
          </div>
        )}
      </div>

      {/* Write Review Modal */}
      {modalOpen && (
        <div className="modal-backdrop" onClick={() => setModalOpen(false)}>
          <div
            className="modal-card"
            style={{ maxWidth: 580, maxHeight: '90vh', overflowY: 'auto' }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="section-header" style={{ marginBottom: 14 }}>
              <h2 style={{ fontSize: '1.15rem' }}>Đánh giá &amp; nhận xét</h2>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => setModalOpen(false)}
              >
                ✕
              </button>
            </div>

            <div
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: 12,
                padding: 10,
                borderRadius: 10,
                background: 'var(--surface-alt)',
                marginBottom: 14,
              }}
            >
              <img
                src={resolveProductImage(product.thumbnailUrl)}
                alt={product.name}
                style={{ width: 52, height: 52, objectFit: 'contain', background: '#fff', padding: 4, borderRadius: 8 }}
                onError={(e) => {
                  e.currentTarget.onerror = null;
                  e.currentTarget.src = FALLBACK_IMAGE;
                }}
              />
              <strong style={{ fontSize: '0.94rem' }}>{product.name}</strong>
            </div>

            {error && <div className="alert alert-error">{error}</div>}

            <form onSubmit={handleSubmit}>
              <div className="form-label">Đánh giá chung</div>
              <div className="star-picker-grid">
                {[1, 2, 3, 4, 5].map((s) => (
                  <button
                    key={s}
                    type="button"
                    className={`star-pick-btn${form.rating >= s ? ' active' : ''}`}
                    onClick={() => setForm({ ...form, rating: s })}
                  >
                    <span className="star-pick-icon">★</span>
                    <span className="star-pick-label">{SENTIMENT_LABELS[s]}</span>
                  </button>
                ))}
              </div>

              <div className="form-label" style={{ marginBottom: 6 }}>
                Theo trải nghiệm
              </div>
              <div
                style={{
                  background: 'var(--surface-alt)',
                  borderRadius: 10,
                  padding: '6px 12px',
                  marginBottom: 14,
                }}
              >
                {[
                  { key: 'performanceRating', title: 'Hiệu năng / Chất liệu', labels: PERF_LABELS },
                  { key: 'batteryRating', title: 'Pin / Độ bền', labels: BAT_LABELS },
                  { key: 'qualityRating', title: 'Hoàn thiện / Trải nghiệm', labels: QUAL_LABELS },
                ].map((crit) => (
                  <div key={crit.key} className="criteria-pick-row">
                    <span>{crit.title}</span>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                      <div>
                        {[1, 2, 3, 4, 5].map((s) => (
                          <button
                            key={s}
                            type="button"
                            className={`mini-star-btn${form[crit.key] >= s ? ' active' : ''}`}
                            onClick={() => setForm({ ...form, [crit.key]: s })}
                          >
                            ★
                          </button>
                        ))}
                      </div>
                      <span style={{ fontSize: '0.76rem', color: 'var(--primary)', fontWeight: 700, minWidth: 86, textAlign: 'right' }}>
                        {crit.labels[form[crit.key]]}
                      </span>
                    </div>
                  </div>
                ))}
              </div>

              <div className="form-group">
                <textarea
                  className="textarea"
                  rows={4}
                  required
                  minLength={10}
                  placeholder="Xin mời chia sẻ một số cảm nhận về sản phẩm (nhập tối thiểu 10 ký tự)..."
                  value={form.comment}
                  onChange={(e) => setForm({ ...form, comment: e.target.value })}
                />
              </div>

              <button
                type="submit"
                className="btn btn-primary"
                style={{ width: '100%', padding: '12px 16px' }}
                disabled={submitting}
              >
                {submitting ? 'Đang gửi...' : 'GỬI ĐÁNH GIÁ'}
              </button>
            </form>
          </div>
        </div>
      )}
    </section>
  );
}
