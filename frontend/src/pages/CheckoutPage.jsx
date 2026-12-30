import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, formatVnd } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import MockPaymentModal from '../components/MockPaymentModal';

export default function CheckoutPage() {
  const { user } = useAuth();
  const { cart, fetchCart } = useCart();
  const navigate = useNavigate();

  const [addresses, setAddresses] = useState([]);
  const [selectedAddressId, setSelectedAddressId] = useState('');
  const [shippingName, setShippingName] = useState(user?.fullName || '');
  const [shippingPhone, setShippingPhone] = useState(user?.phone || '');
  const [shippingAddress, setShippingAddress] = useState('');
  const [note, setNote] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('COD');

  const [couponCode, setCouponCode] = useState('');
  const [couponInfo, setCouponInfo] = useState(null);
  const [couponError, setCouponError] = useState('');
  const [validatingCoupon, setValidatingCoupon] = useState(false);

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [pendingOnlineOrder, setPendingOnlineOrder] = useState(null);

  useEffect(() => {
    api
      .get('/api/v1/addresses')
      .then(({ data }) => {
        const list = data || [];
        setAddresses(list);
        const def = list.find((a) => a.isDefault) || list[0];
        if (def) {
          applyAddress(def);
        }
      })
      .catch(() => {
        // user can enter address manually
      });
  }, []);

  const applyAddress = (addr) => {
    setSelectedAddressId(String(addr.id));
    setShippingName(addr.recipientName || '');
    setShippingPhone(addr.phone || '');
    const parts = [addr.street, addr.ward, addr.district, addr.city].filter(Boolean);
    setShippingAddress(parts.join(', '));
  };

  const handleValidateCoupon = async () => {
    if (!couponCode.trim()) return;
    setValidatingCoupon(true);
    setCouponError('');
    setCouponInfo(null);
    try {
      const { data } = await api.post('/api/v1/coupons/validate', {
        code: couponCode.trim().toUpperCase(),
        orderAmount: Number(cart.totalAmount || 0),
      });
      if (data?.valid) {
        setCouponInfo(data);
      } else {
        setCouponError(data?.message || 'Mã giảm giá không hợp lệ');
      }
    } catch (err) {
      setCouponError(err.message || 'Không thể kiểm tra mã giảm giá');
    } finally {
      setValidatingCoupon(false);
    }
  };

  const handlePlaceOrder = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const payload = {
        shippingName: shippingName.trim(),
        shippingPhone: shippingPhone.trim(),
        shippingAddress: shippingAddress.trim(),
        note: note.trim() || null,
        paymentMethod,
        couponCode: couponInfo?.valid ? couponInfo.code : null,
      };
      const { data: order } = await api.post('/api/v1/orders', payload);
      await fetchCart();
      window.dispatchEvent(new CustomEvent('shopmini:notifications-updated'));

      if (paymentMethod === 'ONLINE') {
        setPendingOnlineOrder(order);
      } else {
        navigate('/orders', {
          state: { flash: `Đặt hàng thành công! Mã đơn hàng: ${order.orderCode}` },
        });
      }
    } catch (err) {
      setError(err.message || 'Đặt hàng thất bại');
    } finally {
      setSubmitting(false);
    }
  };

  const subtotal = Number(cart.totalAmount || 0);
  const discount = couponInfo?.valid ? Number(couponInfo.discountAmount || 0) : 0;
  const finalAmount = Math.max(0, subtotal - discount);

  if (!cart.items || (cart.items.length === 0 && !pendingOnlineOrder)) {
    return (
      <div className="card empty-state">
        <p>Giỏ hàng của bạn đang trống, không thể đặt hàng.</p>
        <Link to="/" className="btn btn-primary">
          Mua sắm ngay
        </Link>
      </div>
    );
  }

  return (
    <div>
      <div className="section-header">
        <h1>Thanh toán đơn hàng</h1>
        <Link to="/cart" className="btn btn-secondary btn-sm">
          Quay lại giỏ hàng
        </Link>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <form className="two-col" onSubmit={handlePlaceOrder}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          <div className="card">
            <h2 className="card-title">1. Thông tin giao hàng</h2>

            {addresses.length > 0 && (
              <div className="form-group">
                <label className="form-label">Chọn từ sổ địa chỉ đã lưu</label>
                <select
                  className="select"
                  value={selectedAddressId}
                  onChange={(e) => {
                    const found = addresses.find((a) => String(a.id) === e.target.value);
                    if (found) applyAddress(found);
                    else setSelectedAddressId('');
                  }}
                >
                  <option value="">-- Nhập địa chỉ mới --</option>
                  {addresses.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.recipientName} ({a.phone}) — {a.street}, {a.city}
                      {a.isDefault ? ' [Mặc định]' : ''}
                    </option>
                  ))}
                </select>
              </div>
            )}

            <div className="form-row">
              <div className="form-group">
                <label className="form-label">Tên người nhận *</label>
                <input
                  type="text"
                  className="input"
                  required
                  value={shippingName}
                  onChange={(e) => setShippingName(e.target.value)}
                  placeholder="Nguyễn Văn A"
                />
              </div>
              <div className="form-group">
                <label className="form-label">Số điện thoại *</label>
                <input
                  type="text"
                  className="input"
                  required
                  value={shippingPhone}
                  onChange={(e) => setShippingPhone(e.target.value)}
                  placeholder="0901234567"
                />
              </div>
            </div>

            <div className="form-group">
              <label className="form-label">Địa chỉ giao hàng *</label>
              <input
                type="text"
                className="input"
                required
                value={shippingAddress}
                onChange={(e) => setShippingAddress(e.target.value)}
                placeholder="Số nhà, đường, phường/xã, quận/huyện, tỉnh/thành phố"
              />
            </div>

            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">Ghi chú đơn hàng</label>
              <textarea
                className="textarea"
                rows={2}
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="Ví dụ: Giao giờ hành chính..."
              />
            </div>
          </div>

          <div className="card">
            <h2 className="card-title">2. Phương thức thanh toán</h2>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <label
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: 10,
                  padding: 12,
                  border: `1.5px solid ${paymentMethod === 'COD' ? 'var(--primary)' : 'var(--border)'}`,
                  borderRadius: 8,
                  cursor: 'pointer',
                }}
              >
                <input
                  type="radio"
                  name="paymentMethod"
                  value="COD"
                  checked={paymentMethod === 'COD'}
                  onChange={() => setPaymentMethod('COD')}
                />
                <div>
                  <strong>Thanh toán khi nhận hàng (COD)</strong>
                  <div style={{ fontSize: '0.84rem', color: 'var(--text-muted)' }}>
                    Đơn hàng được xác nhận ngay lập tức, thanh toán tiền mặt khi nhận hàng.
                  </div>
                </div>
              </label>

              <label
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: 10,
                  padding: 12,
                  border: `1.5px solid ${paymentMethod === 'ONLINE' ? 'var(--primary)' : 'var(--border)'}`,
                  borderRadius: 8,
                  cursor: 'pointer',
                }}
              >
                <input
                  type="radio"
                  name="paymentMethod"
                  value="ONLINE"
                  checked={paymentMethod === 'ONLINE'}
                  onChange={() => setPaymentMethod('ONLINE')}
                />
                <div>
                  <strong>Thanh toán Online (Mô phỏng)</strong>
                  <div style={{ fontSize: '0.84rem', color: 'var(--text-muted)' }}>
                    Mở cổng thanh toán mô phỏng để xác nhận thành công hoặc thất bại ngay lập tức.
                  </div>
                </div>
              </label>
            </div>
          </div>
        </div>

        <div className="card">
          <h2 className="card-title">Đơn hàng ({cart.totalItems} sản phẩm)</h2>

          <div style={{ marginBottom: 16 }}>
            {cart.items.map((item) => (
              <div
                key={item.variantId}
                className="summary-row"
                style={{ fontSize: '0.88rem', alignItems: 'flex-start' }}
              >
                <div>
                  <div style={{ fontWeight: 600 }}>{item.productName}</div>
                  <div style={{ color: 'var(--text-muted)' }}>
                    {item.variantName} × {item.quantity}
                  </div>
                </div>
                <strong style={{ whiteSpace: 'nowrap' }}>{formatVnd(item.lineTotal)}</strong>
              </div>
            ))}
          </div>

          <div className="form-group">
            <label className="form-label">Mã giảm giá (gợi ý: SHOPMINI10, GIAM50K)</label>
            <div style={{ display: 'flex', gap: 8 }}>
              <input
                type="text"
                className="input"
                value={couponCode}
                onChange={(e) => setCouponCode(e.target.value)}
                placeholder="Nhập mã giảm giá"
              />
              <button
                type="button"
                className="btn btn-secondary"
                disabled={validatingCoupon || !couponCode.trim()}
                onClick={handleValidateCoupon}
              >
                {validatingCoupon ? '...' : 'Áp dụng'}
              </button>
            </div>
            {couponInfo?.valid && (
              <div style={{ color: 'var(--success)', fontSize: '0.85rem', marginTop: 4 }}>
                ✓ {couponInfo.message || `Áp dụng mã ${couponInfo.code} thành công`} (−
                {formatVnd(couponInfo.discountAmount)})
              </div>
            )}
            {couponError && (
              <div style={{ color: 'var(--danger)', fontSize: '0.85rem', marginTop: 4 }}>
                {couponError}
              </div>
            )}
          </div>

          <div className="summary-row">
            <span>Tạm tính</span>
            <span>{formatVnd(subtotal)}</span>
          </div>
          <div className="summary-row">
            <span>Giảm giá</span>
            <span style={{ color: 'var(--success)' }}>−{formatVnd(discount)}</span>
          </div>
          <div className="summary-row summary-total">
            <span>Tổng thanh toán</span>
            <span>{formatVnd(finalAmount)}</span>
          </div>

          <button
            type="submit"
            className="btn btn-primary"
            style={{ width: '100%', marginTop: 14 }}
            disabled={submitting}
          >
            {submitting ? 'Đang tạo đơn hàng...' : 'Đặt hàng'}
          </button>
        </div>
      </form>

      {pendingOnlineOrder && (
        <MockPaymentModal
          order={pendingOnlineOrder}
          onClose={() => {
            setPendingOnlineOrder(null);
            navigate('/orders');
          }}
          onCompleted={(result, msg) => {
            const paidOrderId = pendingOnlineOrder.id;
            setPendingOnlineOrder(null);
            navigate('/orders', {
              state: {
                flash: msg,
                syncedOrderId: paidOrderId,
                syncedStatus: result === 'success' ? 'CONFIRMED' : 'CANCELLED',
              },
            });
          }}
        />
      )}
    </div>
  );
}
