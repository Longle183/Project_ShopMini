import React, { useEffect, useState, useCallback } from 'react';
import { useLocation } from 'react-router-dom';
import { api, formatDateTime, formatVnd } from '../api/client';
import MockPaymentModal from '../components/MockPaymentModal';

export const ORDER_STATUS_META = {
  PENDING_PAYMENT: { label: 'Chờ thanh toán', cls: 'badge-warning' },
  CONFIRMED: { label: 'Đã xác nhận', cls: 'badge-info' },
  PROCESSING: { label: 'Đang chuẩn bị', cls: 'badge-primary' },
  SHIPPED: { label: 'Đang giao hàng', cls: 'badge-info' },
  DELIVERED: { label: 'Giao thành công', cls: 'badge-success' },
  CANCELLED: { label: 'Đã hủy', cls: 'badge-danger' },
};

const TRACKING_STEPS = [
  { key: 'PENDING_PAYMENT', label: 'Đặt hàng', icon: '📝' },
  { key: 'CONFIRMED', label: 'Đã xác nhận', icon: '✓' },
  { key: 'PROCESSING', label: 'Đang chuẩn bị', icon: '📦' },
  { key: 'SHIPPED', label: 'Đang giao hàng', icon: '🚚' },
  { key: 'DELIVERED', label: 'Giao thành công', icon: '★' },
];

const STATUS_HINT = {
  PENDING_PAYMENT: 'Đơn hàng đang chờ hoàn tất thanh toán Online để tiến hành xử lý.',
  CONFIRMED: 'Đơn hàng đã được xác nhận thành công, chuẩn bị chuyển sang kho đóng gói.',
  PROCESSING: 'Shop Mini đang kiểm tra, đóng gói cẩn thận và bàn giao cho đơn vị vận chuyển.',
  SHIPPED: 'Đơn hàng đang trên đường giao đến địa chỉ của bạn. Vui lòng giữ liên lạc điện thoại.',
  DELIVERED: 'Đơn hàng đã giao thành công! Cảm ơn bạn đã tin tưởng mua sắm tại Shop Mini.',
};

function OrderTrackingStepper({ order }) {
  if (order.status === 'CANCELLED') {
    return (
      <div className="order-cancelled-banner">
        <span style={{ fontSize: '1.1rem', fontWeight: 900 }}>✕</span>
        <div>
          <strong>Đơn hàng đã bị hủy</strong>
          <div style={{ fontSize: '0.8rem', marginTop: 2 }}>
            Tồn kho sản phẩm đã được hoàn lại tự động.
            {order.paymentMethod === 'ONLINE'
              ? ' Nếu đơn đã thanh toán, trạng thái hoàn tiền đang được xử lý.'
              : ''}
          </div>
        </div>
      </div>
    );
  }

  const activeIdx = Math.max(
    0,
    TRACKING_STEPS.findIndex((s) => s.key === order.status)
  );

  return (
    <div className="order-tracker">
      <div className="order-steps-row">
        {TRACKING_STEPS.map((step, idx) => {
          const isDone = idx < activeIdx || order.status === 'DELIVERED';
          const isActive = idx === activeIdx && order.status !== 'DELIVERED';
          const cls = isActive ? 'active' : isDone ? 'done' : '';
          return (
            <div key={step.key} className={`order-step ${cls}`}>
              <div className="order-step-circle">{isDone ? '✓' : step.icon}</div>
              <div className="order-step-label">{step.label}</div>
            </div>
          );
        })}
      </div>
      <div className="order-step-hint">
        <span>
          <strong>Tiến độ hiện tại:</strong> {STATUS_HINT[order.status] || 'Đang cập nhật...'}
        </span>
        <span style={{ color: 'var(--primary)', fontWeight: 700 }}>
          Bước {Math.min(activeIdx + 1, 5)} / 5
        </span>
      </div>
    </div>
  );
}

export default function OrdersPage() {
  const location = useLocation();
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [flash, setFlash] = useState(location.state?.flash || '');
  const [syncedOverrides, setSyncedOverrides] = useState(() =>
    location.state?.syncedOrderId && location.state?.syncedStatus
      ? { [location.state.syncedOrderId]: location.state.syncedStatus }
      : {}
  );
  const [error, setError] = useState('');
  const [statusTab, setStatusTab] = useState('ALL');
  const [payOrder, setPayOrder] = useState(null);
  const [busyId, setBusyId] = useState(null);

  const applyOverrides = useCallback((list, overrides) => {
    return (list || []).map((o) => {
      const override = overrides[o.id];
      if (override && o.status === 'PENDING_PAYMENT') {
        return { ...o, status: override };
      }
      return o;
    });
  }, []);

  const loadOrders = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/api/v1/orders?page=0&size=20');
      setOrders(applyOverrides(data?.content || [], syncedOverrides));
    } catch (err) {
      setError(err.message || 'Không thể tải danh sách đơn hàng');
    } finally {
      setLoading(false);
    }
  }, [applyOverrides, syncedOverrides]);

  useEffect(() => {
    loadOrders();
  }, [loadOrders]);

  useEffect(() => {
    const hasPending = orders.some((o) => o.status === 'PENDING_PAYMENT');
    if (!hasPending || !flash) return;
    const timer = setTimeout(() => {
      api
        .get('/api/v1/orders?page=0&size=20')
        .then(({ data }) => setOrders(data?.content || []))
        .catch(() => {});
    }, 2000);
    return () => clearTimeout(timer);
  }, [orders, flash]);

  const handleCancel = async (orderId) => {
    setBusyId(orderId);
    setError('');
    try {
      await api.post(`/api/v1/orders/${orderId}/cancel`, {
        reason: 'Khách hàng yêu cầu hủy đơn',
      });
      setFlash('Đã hủy đơn hàng thành công.');
      window.dispatchEvent(new CustomEvent('shopmini:notifications-updated'));
      await loadOrders();
    } catch (err) {
      setError(err.message || 'Không thể hủy đơn hàng');
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div>
      <div className="section-header">
        <h1>Đơn hàng của tôi</h1>
        <button type="button" className="btn btn-secondary btn-sm" onClick={loadOrders}>
          Làm mới
        </button>
      </div>

      {flash && <div className="alert alert-success">{flash}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      {!loading && orders.length > 0 && (
        <div className="pill-row" style={{ marginBottom: 16 }}>
          {[
            { key: 'ALL', label: `Tất cả (${orders.length})` },
            { key: 'PENDING_PAYMENT', label: 'Chờ thanh toán' },
            { key: 'CONFIRMED', label: 'Đã xác nhận' },
            { key: 'PROCESSING', label: 'Đang chuẩn bị' },
            { key: 'SHIPPED', label: 'Đang giao hàng' },
            { key: 'DELIVERED', label: 'Giao thành công' },
            { key: 'CANCELLED', label: 'Đã hủy' },
          ].map((tab) => {
            const count =
              tab.key === 'ALL'
                ? orders.length
                : orders.filter((o) => o.status === tab.key).length;
            if (tab.key !== 'ALL' && count === 0) return null;
            return (
              <button
                key={tab.key}
                type="button"
                className={`filter-pill${statusTab === tab.key ? ' active' : ''}`}
                onClick={() => setStatusTab(tab.key)}
              >
                {tab.key === 'ALL' ? tab.label : `${tab.label} (${count})`}
              </button>
            );
          })}
        </div>
      )}

      {loading ? (
        <div className="empty-state">Đang tải đơn hàng...</div>
      ) : orders.length === 0 ? (
        <div className="card empty-state">Bạn chưa có đơn hàng nào.</div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          {orders
            .filter((o) => statusTab === 'ALL' || o.status === statusTab)
            .map((order) => {
            const meta = ORDER_STATUS_META[order.status] || {
              label: order.status,
              cls: 'badge-muted',
            };
            const canCancel =
              order.status === 'PENDING_PAYMENT' || order.status === 'CONFIRMED';

            return (
              <div key={order.id} className="card">
                <div className="section-header" style={{ marginBottom: 12 }}>
                  <div>
                    <strong>{order.orderCode}</strong>
                    <span style={{ marginLeft: 10, fontSize: '0.85rem', color: 'var(--text-muted)' }}>
                      {formatDateTime(order.createdAt)}
                    </span>
                  </div>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                    <span className="badge badge-muted">
                      {order.paymentMethod === 'ONLINE' ? 'Thanh toán Online' : 'COD'}
                    </span>
                    <span className={`badge ${meta.cls}`}>{meta.label}</span>
                  </div>
                </div>

                <OrderTrackingStepper order={order} />

                <div style={{ fontSize: '0.88rem', color: 'var(--text-muted)', marginBottom: 12 }}>
                  Người nhận: <strong>{order.shippingName}</strong> ({order.shippingPhone}) —{' '}
                  {order.shippingAddress}
                </div>

                <div className="table-wrap" style={{ marginBottom: 12 }}>
                  <table className="table">
                    <thead>
                      <tr>
                        <th>Sản phẩm</th>
                        <th>Đơn giá</th>
                        <th>SL</th>
                        <th>Thành tiền</th>
                      </tr>
                    </thead>
                    <tbody>
                      {(order.items || []).map((item) => (
                        <tr key={item.id}>
                          <td>
                            <div style={{ fontWeight: 600 }}>{item.productName}</div>
                            <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                              {item.variantName} ({item.sku})
                            </div>
                          </td>
                          <td>{formatVnd(item.unitPrice)}</td>
                          <td>{item.quantity}</td>
                          <td>{formatVnd(item.lineTotal)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>

                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    flexWrap: 'wrap',
                    gap: 12,
                  }}
                >
                  <div style={{ fontSize: '0.92rem' }}>
                    {Number(order.discountAmount || 0) > 0 && (
                      <span style={{ color: 'var(--success)', marginRight: 14 }}>
                        Giảm giá ({order.couponCode}): −{formatVnd(order.discountAmount)}
                      </span>
                    )}
                    <span>
                      Tổng thanh toán:{' '}
                      <strong style={{ color: 'var(--primary)', fontSize: '1.08rem' }}>
                        {formatVnd(order.finalAmount)}
                      </strong>
                    </span>
                  </div>

                  <div style={{ display: 'flex', gap: 8 }}>
                    {order.status === 'PENDING_PAYMENT' && (
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        onClick={() => setPayOrder(order)}
                      >
                        Thanh toán ngay
                      </button>
                    )}
                    {canCancel && (
                      <button
                        type="button"
                        className="btn btn-outline-danger btn-sm"
                        disabled={busyId === order.id}
                        onClick={() => handleCancel(order.id)}
                      >
                        {busyId === order.id ? 'Đang hủy...' : 'Hủy đơn'}
                      </button>
                    )}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {payOrder && (
        <MockPaymentModal
          order={payOrder}
          onClose={() => setPayOrder(null)}
          onCompleted={(result, msg) => {
            const paidOrderId = payOrder.id;
            const nextStatus = result === 'success' ? 'CONFIRMED' : 'CANCELLED';
            setSyncedOverrides((prev) => ({ ...prev, [paidOrderId]: nextStatus }));
            setOrders((prev) =>
              prev.map((o) => (o.id === paidOrderId ? { ...o, status: nextStatus } : o))
            );
            setPayOrder(null);
            setFlash(msg);
            loadOrders();
          }}
        />
      )}
    </div>
  );
}
