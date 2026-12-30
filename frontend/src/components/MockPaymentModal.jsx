import React, { useState } from 'react';
import { api, formatVnd } from '../api/client';

export default function MockPaymentModal({ order, onClose, onCompleted }) {
  const [submitting, setSubmitting] = useState(false);
  const [statusNote, setStatusNote] = useState('');
  const [error, setError] = useState('');

  if (!order) return null;

  const resolvePaymentId = async () => {
    if (order.paymentId) return order.paymentId;
    const { data } = await api.get(`/api/v1/payments/order/${order.id}`);
    return data?.id;
  };

  const waitForOrderSync = async (orderId, targetStatus) => {
    setStatusNote('Đang đồng bộ trạng thái đơn hàng...');
    for (let i = 0; i < 12; i += 1) {
      await new Promise((r) => setTimeout(r, 400));
      try {
        const { data } = await api.get(`/api/v1/orders/${orderId}`);
        if (data?.status === targetStatus || (data?.status && data.status !== 'PENDING_PAYMENT')) {
          return true;
        }
      } catch {
        // retry silently
      }
    }
    return false;
  };

  const handleConfirm = async () => {
    setSubmitting(true);
    setStatusNote('Đang xác nhận thanh toán...');
    setError('');
    try {
      const paymentId = await resolvePaymentId();
      await api.post(`/api/v1/payments/${paymentId}/mock-confirm`);
      await waitForOrderSync(order.id, 'CONFIRMED');
      window.dispatchEvent(new CustomEvent('shopmini:notifications-updated'));
      onCompleted('success', 'Thanh toán thành công! Đơn hàng đã được xác nhận.');
    } catch (err) {
      setError(err.message || 'Không thể xác nhận thanh toán');
    } finally {
      setSubmitting(false);
      setStatusNote('');
    }
  };

  const handleFail = async () => {
    setSubmitting(true);
    setStatusNote('Đang xử lý hủy thanh toán...');
    setError('');
    try {
      const paymentId = await resolvePaymentId();
      await api.post(`/api/v1/payments/${paymentId}/mock-fail`, {
        reason: 'Người dùng giả lập thanh toán thất bại',
      });
      await waitForOrderSync(order.id, 'CANCELLED');
      window.dispatchEvent(new CustomEvent('shopmini:notifications-updated'));
      onCompleted('failed', 'Thanh toán thất bại. Đơn hàng đã được hủy và hoàn lại tồn kho.');
    } catch (err) {
      setError(err.message || 'Không thể xử lý thanh toán thất bại');
    } finally {
      setSubmitting(false);
      setStatusNote('');
    }
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal-card">
        <div className="section-header" style={{ marginBottom: 12 }}>
          <h2 style={{ fontSize: '1.2rem' }}>Cổng thanh toán mô phỏng</h2>
          <span className="badge badge-info">ONLINE</span>
        </div>

        <p style={{ color: 'var(--text-muted)', marginTop: 0 }}>
          Môi trường sandbox mô phỏng thanh toán trực tuyến (PayOS / QR) cho đơn hàng của bạn.
        </p>

        <div
          style={{
            background: 'var(--surface-alt)',
            padding: 16,
            borderRadius: 10,
            marginBottom: 16,
          }}
        >
          <div className="summary-row">
            <span>Mã đơn hàng</span>
            <strong>{order.orderCode}</strong>
          </div>
          <div className="summary-row" style={{ marginBottom: 0 }}>
            <span>Số tiền thanh toán</span>
            <strong style={{ color: 'var(--primary)', fontSize: '1.15rem' }}>
              {formatVnd(order.finalAmount)}
            </strong>
          </div>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <button
            type="button"
            className="btn btn-success"
            disabled={submitting}
            onClick={handleConfirm}
          >
            {submitting ? (statusNote || 'Đang xử lý...') : 'Giả lập thanh toán thành công'}
          </button>
          <button
            type="button"
            className="btn btn-danger"
            disabled={submitting}
            onClick={handleFail}
          >
            {submitting ? 'Đang xử lý...' : 'Giả lập thanh toán thất bại'}
          </button>
          <button
            type="button"
            className="btn btn-secondary"
            disabled={submitting}
            onClick={onClose}
          >
            Để sau (xem trong Đơn hàng)
          </button>
        </div>
      </div>
    </div>
  );
}
