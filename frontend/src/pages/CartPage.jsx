import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useCart } from '../context/CartContext';
import { FALLBACK_IMAGE, formatVnd } from '../api/client';

export default function CartPage() {
  const { cart, loading, updateItem, removeItem, clearCart } = useCart();
  const navigate = useNavigate();
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');

  const handleUpdateQty = async (variantId, nextQty) => {
    setBusyId(variantId);
    setError('');
    try {
      if (nextQty <= 0) {
        await removeItem(variantId);
      } else {
        await updateItem(variantId, nextQty);
      }
    } catch (err) {
      setError(err.message || 'Không thể cập nhật số lượng');
    } finally {
      setBusyId(null);
    }
  };

  const handleRemove = async (variantId) => {
    setBusyId(variantId);
    setError('');
    try {
      await removeItem(variantId);
    } catch (err) {
      setError(err.message || 'Không thể xóa sản phẩm');
    } finally {
      setBusyId(null);
    }
  };

  const handleClear = async () => {
    setError('');
    try {
      await clearCart();
    } catch (err) {
      setError(err.message || 'Không thể xóa giỏ hàng');
    }
  };

  if (loading) {
    return <div className="empty-state">Đang tải giỏ hàng...</div>;
  }

  return (
    <div>
      <div className="section-header">
        <h1>Giỏ hàng của bạn</h1>
        {cart.items?.length > 0 && (
          <button type="button" className="btn btn-outline-danger btn-sm" onClick={handleClear}>
            Xóa toàn bộ giỏ hàng
          </button>
        )}
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {!cart.items || cart.items.length === 0 ? (
        <div className="card empty-state">
          <p>Giỏ hàng hiện đang trống.</p>
          <Link to="/" className="btn btn-primary">
            Tiếp tục mua sắm
          </Link>
        </div>
      ) : (
        <div className="two-col">
          <div className="card table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Sản phẩm</th>
                  <th>Đơn giá</th>
                  <th>Số lượng</th>
                  <th>Thành tiền</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {cart.items.map((item) => (
                  <tr key={item.variantId}>
                    <td>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                        <img
                          src={item.imageUrl || FALLBACK_IMAGE}
                          alt={item.productName}
                          style={{ width: 56, height: 56, objectFit: 'cover', borderRadius: 8 }}
                          onError={(e) => {
                            e.currentTarget.onerror = null;
                            e.currentTarget.src = FALLBACK_IMAGE;
                          }}
                        />
                        <div>
                          <Link
                            to={`/products/${item.productId}`}
                            style={{ fontWeight: 600, color: 'var(--text)' }}
                          >
                            {item.productName}
                          </Link>
                          <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                            {item.variantName} · SKU: {item.sku}
                          </div>
                        </div>
                      </div>
                    </td>
                    <td>{formatVnd(item.unitPrice)}</td>
                    <td>
                      <div className="qty-control">
                        <button
                          type="button"
                          disabled={busyId === item.variantId}
                          onClick={() => handleUpdateQty(item.variantId, item.quantity - 1)}
                        >
                          −
                        </button>
                        <span>{item.quantity}</span>
                        <button
                          type="button"
                          disabled={busyId === item.variantId}
                          onClick={() => handleUpdateQty(item.variantId, item.quantity + 1)}
                        >
                          +
                        </button>
                      </div>
                    </td>
                    <td style={{ fontWeight: 700 }}>{formatVnd(item.lineTotal)}</td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-outline-danger btn-sm"
                        disabled={busyId === item.variantId}
                        onClick={() => handleRemove(item.variantId)}
                      >
                        Xóa
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="card">
            <h2 className="card-title">Tóm tắt đơn hàng</h2>
            <div className="summary-row">
              <span>Tổng số lượng</span>
              <strong>{cart.totalItems} sản phẩm</strong>
            </div>
            <div className="summary-row summary-total">
              <span>Tạm tính</span>
              <span>{formatVnd(cart.totalAmount)}</span>
            </div>
            <button
              type="button"
              className="btn btn-primary"
              style={{ width: '100%', marginTop: 14 }}
              onClick={() => navigate('/checkout')}
            >
              Tiến hành đặt hàng
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
