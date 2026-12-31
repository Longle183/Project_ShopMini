import React, { useEffect, useState, useCallback } from 'react';
import { api, formatDateTime, formatVnd } from '../api/client';
import { ORDER_STATUS_META } from './OrdersPage';
import AdminProductEditor from '../components/AdminProductEditor';

const NEXT_STATUS_OPTIONS = {
  PENDING_PAYMENT: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['PROCESSING', 'CANCELLED'],
  PROCESSING: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['DELIVERED'],
  DELIVERED: [],
  CANCELLED: [],
};

export default function AdminPage() {
  const [activeTab, setActiveTab] = useState('orders');
  const [flash, setFlash] = useState('');
  const [error, setError] = useState('');

  // Orders state
  const [orders, setOrders] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');

  // Catalog state
  const [categories, setCategories] = useState([]);
  const [brands, setBrands] = useState([]);
  const [products, setProducts] = useState([]);
  const [selectedProductDetail, setSelectedProductDetail] = useState(null);
  const [editingProduct, setEditingProduct] = useState(null);
  const [stockInputs, setStockInputs] = useState({});

  // Coupons state
  const [coupons, setCoupons] = useState([]);

  // Reviews state
  const [reviews, setReviews] = useState([]);
  const [replyInputs, setReplyInputs] = useState({});

  // Customer chat state
  const [chatConvs, setChatConvs] = useState([]);
  const [selectedChatCustomer, setSelectedChatCustomer] = useState(null);
  const [chatMessages, setChatMessages] = useState([]);
  const [chatReplyText, setChatReplyText] = useState('');

  // Forms
  const [catForm, setCatForm] = useState({ name: '', description: '' });
  const [brandForm, setBrandForm] = useState({ name: '', description: '' });
  const [couponForm, setCouponForm] = useState({
    code: '',
    description: '',
    discountType: 'PERCENTAGE',
    discountValue: '10',
    minOrderAmount: '100000',
    maxDiscountAmount: '200000',
    usageLimit: '100',
  });

  const notify = (msg) => {
    setError('');
    setFlash(msg);
  };

  const fail = (err, fallback) => {
    setFlash('');
    setError(err?.message || fallback);
  };

  const loadOrders = useCallback(async () => {
    try {
      const q = new URLSearchParams({ page: '0', size: '30' });
      if (statusFilter) q.set('status', statusFilter);
      const { data } = await api.get(`/api/v1/admin/orders?${q.toString()}`);
      setOrders(data?.content || []);
    } catch (err) {
      fail(err, 'Không thể tải danh sách đơn hàng');
    }
  }, [statusFilter]);

  const loadCatalog = useCallback(async () => {
    try {
      const [cRes, bRes, pRes] = await Promise.all([
        api.get('/api/v1/categories'),
        api.get('/api/v1/brands'),
        api.get('/api/v1/products?page=0&size=50'),
      ]);
      setCategories(cRes.data || []);
      setBrands(bRes.data || []);
      setProducts(pRes.data?.content || []);
    } catch (err) {
      fail(err, 'Không thể tải dữ liệu danh mục & sản phẩm');
    }
  }, []);

  const loadCoupons = useCallback(async () => {
    try {
      const { data } = await api.get('/api/v1/admin/coupons?page=0&size=50');
      setCoupons(data?.content || []);
    } catch (err) {
      fail(err, 'Không thể tải danh sách mã giảm giá');
    }
  }, []);

  const loadReviews = useCallback(async () => {
    try {
      const { data } = await api.get('/api/v1/admin/products/reviews?page=0&size=50');
      const list = data?.content || [];
      setReviews(list);
      const init = {};
      list.forEach((r) => {
        init[r.id] = r.adminReply || '';
      });
      setReplyInputs(init);
    } catch (err) {
      fail(err, 'Không thể tải danh sách đánh giá');
    }
  }, []);

  const loadChatConvs = useCallback(async () => {
    try {
      const { data } = await api.get('/api/v1/notifications/chat/admin/conversations');
      setChatConvs(data || []);
    } catch (err) {
      fail(err, 'Không thể tải danh sách hội thoại');
    }
  }, []);

  const loadChatThread = useCallback(async (customerId) => {
    if (!customerId) return;
    try {
      const { data } = await api.get(
        `/api/v1/notifications/chat/admin/conversations/${customerId}`
      );
      setChatMessages(data || []);
      await loadChatConvs();
    } catch (err) {
      fail(err, 'Không thể tải tin nhắn khách hàng');
    }
  }, [loadChatConvs]);

  useEffect(() => {
    if (activeTab === 'orders') loadOrders();
    if (activeTab === 'products' || activeTab === 'taxonomy') loadCatalog();
    if (activeTab === 'coupons') loadCoupons();
    if (activeTab === 'reviews') loadReviews();
    if (activeTab === 'chat') loadChatConvs();
  }, [activeTab, loadOrders, loadCatalog, loadCoupons, loadReviews, loadChatConvs]);

  const handleUpdateOrderStatus = async (orderId, nextStatus) => {
    try {
      await api.patch(`/api/v1/admin/orders/${orderId}/status`, { status: nextStatus });
      notify(`Đã cập nhật trạng thái đơn #${orderId} sang ${ORDER_STATUS_META[nextStatus]?.label || nextStatus}`);
      await loadOrders();
    } catch (err) {
      fail(err, 'Không thể cập nhật trạng thái đơn hàng');
    }
  };

  const handleCreateCategory = async (e) => {
    e.preventDefault();
    try {
      await api.post('/api/v1/admin/categories', {
        name: catForm.name.trim(),
        description: catForm.description.trim() || null,
        active: true,
      });
      setCatForm({ name: '', description: '' });
      notify('Tạo danh mục mới thành công!');
      await loadCatalog();
    } catch (err) {
      fail(err, 'Không thể tạo danh mục');
    }
  };

  const handleCreateBrand = async (e) => {
    e.preventDefault();
    try {
      await api.post('/api/v1/admin/brands', {
        name: brandForm.name.trim(),
        description: brandForm.description.trim() || null,
        active: true,
      });
      setBrandForm({ name: '', description: '' });
      notify('Tạo thương hiệu mới thành công!');
      await loadCatalog();
    } catch (err) {
      fail(err, 'Không thể tạo thương hiệu');
    }
  };

  const handleEditProduct = async (productId) => {
    try {
      const { data } = await api.get(`/api/v1/products/${productId}`);
      setEditingProduct(data);
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } catch (err) {
      fail(err, 'Không thể tải chi tiết sản phẩm để chỉnh sửa');
    }
  };

  const handleInspectProduct = async (productId) => {
    try {
      const { data } = await api.get(`/api/v1/products/${productId}`);
      setSelectedProductDetail(data);
      const init = {};
      (data?.variants || []).forEach((v) => {
        init[v.id] = String(v.stockQuantity);
      });
      setStockInputs(init);
    } catch (err) {
      fail(err, 'Không thể tải biến thể sản phẩm');
    }
  };

  const handleUpdateStock = async (variantId) => {
    const qty = Number(stockInputs[variantId]);
    if (Number.isNaN(qty) || qty < 0) return;
    try {
      await api.patch(`/api/v1/admin/variants/${variantId}/stock`, { stockQuantity: qty });
      notify('Cập nhật tồn kho biến thể thành công!');
      if (selectedProductDetail) {
        await handleInspectProduct(selectedProductDetail.id);
      }
    } catch (err) {
      fail(err, 'Không thể cập nhật tồn kho');
    }
  };

  const handleCreateCoupon = async (e) => {
    e.preventDefault();
    try {
      await api.post('/api/v1/admin/coupons', {
        code: couponForm.code.trim().toUpperCase(),
        description: couponForm.description.trim() || null,
        discountType: couponForm.discountType,
        discountValue: Number(couponForm.discountValue),
        minOrderAmount: couponForm.minOrderAmount ? Number(couponForm.minOrderAmount) : 0,
        maxDiscountAmount: couponForm.maxDiscountAmount ? Number(couponForm.maxDiscountAmount) : null,
        usageLimit: couponForm.usageLimit ? Number(couponForm.usageLimit) : null,
        active: true,
      });
      setCouponForm({
        code: '',
        description: '',
        discountType: 'PERCENTAGE',
        discountValue: '10',
        minOrderAmount: '100000',
        maxDiscountAmount: '200000',
        usageLimit: '100',
      });
      notify('Tạo mã giảm giá thành công!');
      await loadCoupons();
    } catch (err) {
      fail(err, 'Không thể tạo mã giảm giá');
    }
  };

  const handleReplyReview = async (reviewId) => {
    const text = (replyInputs[reviewId] || '').trim();
    if (!text) return;
    try {
      await api.post(`/api/v1/admin/products/reviews/${reviewId}/reply`, { reply: text });
      notify(`Đã gửi phản hồi QTV cho đánh giá #${reviewId}!`);
      await loadReviews();
    } catch (err) {
      fail(err, 'Không thể gửi phản hồi');
    }
  };

  const handleDeleteReview = async (reviewId) => {
    try {
      await api.delete(`/api/v1/admin/products/reviews/${reviewId}`);
      notify(`Đã xóa đánh giá #${reviewId}`);
      await loadReviews();
    } catch (err) {
      fail(err, 'Không thể xóa đánh giá');
    }
  };

  const handleSendAdminChat = async (e) => {
    e.preventDefault();
    if (!selectedChatCustomer || !chatReplyText.trim()) return;
    try {
      await api.post(
        `/api/v1/notifications/chat/admin/conversations/${selectedChatCustomer.customerId}/reply`,
        { content: chatReplyText.trim(), senderName: 'Quản trị viên Shop Mini' }
      );
      setChatReplyText('');
      await loadChatThread(selectedChatCustomer.customerId);
    } catch (err) {
      fail(err, 'Không thể gửi tin nhắn phản hồi');
    }
  };

  return (
    <div>
      <div className="section-header">
        <h1>Bảng điều khiển Quản trị</h1>
        <span className="badge badge-primary">ADMIN</span>
      </div>

      <div className="tabs">
        <button
          type="button"
          className={`tab-btn${activeTab === 'orders' ? ' active' : ''}`}
          onClick={() => setActiveTab('orders')}
        >
          Đơn hàng
        </button>
        <button
          type="button"
          className={`tab-btn${activeTab === 'products' ? ' active' : ''}`}
          onClick={() => setActiveTab('products')}
        >
          Sản phẩm / Tồn kho
        </button>
        <button
          type="button"
          className={`tab-btn${activeTab === 'taxonomy' ? ' active' : ''}`}
          onClick={() => setActiveTab('taxonomy')}
        >
          Danh mục & Thương hiệu
        </button>
        <button
          type="button"
          className={`tab-btn${activeTab === 'coupons' ? ' active' : ''}`}
          onClick={() => setActiveTab('coupons')}
        >
          Mã giảm giá
        </button>
        <button
          type="button"
          className={`tab-btn${activeTab === 'reviews' ? ' active' : ''}`}
          onClick={() => setActiveTab('reviews')}
        >
          Đánh giá
        </button>
        <button
          type="button"
          className={`tab-btn${activeTab === 'chat' ? ' active' : ''}`}
          onClick={() => setActiveTab('chat')}
        >
          Tin nhắn KH
        </button>
      </div>

      {flash && <div className="alert alert-success">{flash}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      {activeTab === 'orders' && (
        <div className="card">
          <div className="section-header">
            <h2 className="card-title" style={{ marginBottom: 0 }}>
              Quản lý đơn hàng ({orders.length})
            </h2>
            <select
              className="select"
              style={{ width: 220 }}
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
            >
              <option value="">Tất cả trạng thái</option>
              {Object.entries(ORDER_STATUS_META).map(([k, v]) => (
                <option key={k} value={k}>
                  {v.label}
                </option>
              ))}
            </select>
          </div>

          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Mã đơn</th>
                  <th>Khách hàng</th>
                  <th>Thanh toán</th>
                  <th>Tổng tiền</th>
                  <th>Trạng thái</th>
                  <th>Ngày tạo</th>
                  <th>Cập nhật</th>
                </tr>
              </thead>
              <tbody>
                {orders.map((order) => {
                  const meta = ORDER_STATUS_META[order.status] || {
                    label: order.status,
                    cls: 'badge-muted',
                  };
                  const nextStates = NEXT_STATUS_OPTIONS[order.status] || [];
                  const handleReplyReview = async (reviewId) => {
    const text = (replyInputs[reviewId] || '').trim();
    if (!text) return;
    try {
      await api.post(`/api/v1/admin/products/reviews/${reviewId}/reply`, { reply: text });
      notify(`Đã gửi phản hồi QTV cho đánh giá #${reviewId}!`);
      await loadReviews();
    } catch (err) {
      fail(err, 'Không thể gửi phản hồi');
    }
  };

  const handleDeleteReview = async (reviewId) => {
    try {
      await api.delete(`/api/v1/admin/products/reviews/${reviewId}`);
      notify(`Đã xóa đánh giá #${reviewId}`);
      await loadReviews();
    } catch (err) {
      fail(err, 'Không thể xóa đánh giá');
    }
  };

  const handleSendAdminChat = async (e) => {
    e.preventDefault();
    if (!selectedChatCustomer || !chatReplyText.trim()) return;
    try {
      await api.post(
        `/api/v1/notifications/chat/admin/conversations/${selectedChatCustomer.customerId}/reply`,
        { content: chatReplyText.trim(), senderName: 'Quản trị viên Shop Mini' }
      );
      setChatReplyText('');
      await loadChatThread(selectedChatCustomer.customerId);
    } catch (err) {
      fail(err, 'Không thể gửi tin nhắn phản hồi');
    }
  };

  return (
                    <tr key={order.id}>
                      <td>
                        <strong>{order.orderCode}</strong>
                      </td>
                      <td>
                        <div>{order.shippingName}</div>
                        <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                          {order.shippingPhone}
                        </div>
                      </td>
                      <td>{order.paymentMethod}</td>
                      <td>
                        <strong>{formatVnd(order.finalAmount)}</strong>
                      </td>
                      <td>
                        <span className={`badge ${meta.cls}`}>{meta.label}</span>
                      </td>
                      <td style={{ fontSize: '0.84rem' }}>{formatDateTime(order.createdAt)}</td>
                      <td>
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          {nextStates.length === 0 ? (
                            <span style={{ color: 'var(--text-muted)', fontSize: '0.82rem' }}>
                              Hoàn tất
                            </span>
                          ) : (
                            nextStates.map((st) => (
                              <button
                                key={st}
                                type="button"
                                className={`btn btn-sm ${
                                  st === 'CANCELLED' ? 'btn-outline-danger' : 'btn-primary'
                                }`}
                                onClick={() => handleUpdateOrderStatus(order.id, st)}
                              >
                                → {ORDER_STATUS_META[st]?.label || st}
                              </button>
                            ))
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {activeTab === 'products' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          <AdminProductEditor
            categories={categories}
            brands={brands}
            editingProduct={editingProduct}
            onCancelEdit={() => setEditingProduct(null)}
            onSaved={async (msg) => {
              setEditingProduct(null);
              notify(msg);
              await loadCatalog();
            }}
            onError={fail}
          />

          <div className="card">
            <h2 className="card-title">Danh sách sản phẩm &amp; Quản lý</h2>
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Tên sản phẩm</th>
                    <th>Danh mục</th>
                    <th>Thương hiệu</th>
                    <th>Giá cơ bản</th>
                    <th>Thao tác</th>
                  </tr>
                </thead>
                <tbody>
                  {products.map((p) => (
                    <tr key={p.id}>
                      <td>#{p.id}</td>
                      <td>
                        <strong>{p.name}</strong>
                      </td>
                      <td>{p.categoryName}</td>
                      <td>{p.brandName}</td>
                      <td>{formatVnd(p.basePrice)}</td>
                      <td>
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            onClick={() => handleEditProduct(p.id)}
                          >
                            Chỉnh sửa
                          </button>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => handleInspectProduct(p.id)}
                          >
                            Tồn kho
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {selectedProductDetail && (
              <div
                style={{
                  marginTop: 20,
                  padding: 16,
                  borderRadius: 10,
                  background: 'var(--surface-alt)',
                }}
              >
                <h3 style={{ marginTop: 0 }}>
                  Biến thể của: {selectedProductDetail.name}
                </h3>
                <div className="table-wrap">
                  <table className="table">
                    <thead>
                      <tr>
                        <th>SKU</th>
                        <th>Tên biến thể</th>
                        <th>Giá</th>
                        <th>Đang giữ chỗ</th>
                        <th>Khả dụng</th>
                        <th>Tổng tồn kho</th>
                        <th></th>
                      </tr>
                    </thead>
                    <tbody>
                      {(selectedProductDetail.variants || []).map((v) => (
                        <tr key={v.id}>
                          <td>{v.sku}</td>
                          <td>{v.variantName}</td>
                          <td>{formatVnd(v.price)}</td>
                          <td>{v.reservedQuantity}</td>
                          <td>
                            <strong>{v.availableStock}</strong>
                          </td>
                          <td>
                            <input
                              type="number"
                              min="0"
                              className="input"
                              style={{ width: 100, padding: '6px 8px' }}
                              value={stockInputs[v.id] ?? v.stockQuantity}
                              onChange={(e) =>
                                setStockInputs({ ...stockInputs, [v.id]: e.target.value })
                              }
                            />
                          </td>
                          <td>
                            <button
                              type="button"
                              className="btn btn-primary btn-sm"
                              onClick={() => handleUpdateStock(v.id)}
                            >
                              Lưu tồn kho
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {activeTab === 'taxonomy' && (
        <div className="two-col">
          <div className="card">
            <h2 className="card-title">Danh mục ({categories.length})</h2>
            <form onSubmit={handleCreateCategory} style={{ marginBottom: 18 }}>
              <div className="form-group">
                <label className="form-label">Tên danh mục *</label>
                <input
                  type="text"
                  className="input"
                  required
                  value={catForm.name}
                  onChange={(e) => setCatForm({ ...catForm, name: e.target.value })}
                />
              </div>
              <div className="form-group">
                <label className="form-label">Mô tả</label>
                <input
                  type="text"
                  className="input"
                  value={catForm.description}
                  onChange={(e) => setCatForm({ ...catForm, description: e.target.value })}
                />
              </div>
              <button type="submit" className="btn btn-primary btn-sm">
                Thêm danh mục
              </button>
            </form>
            <ul style={{ margin: 0, paddingLeft: 18 }}>
              {categories.map((c) => (
                <li key={c.id} style={{ marginBottom: 6 }}>
                  <strong>{c.name}</strong> <span style={{ color: 'var(--text-muted)' }}>({c.slug})</span>
                </li>
              ))}
            </ul>
          </div>

          <div className="card">
            <h2 className="card-title">Thương hiệu ({brands.length})</h2>
            <form onSubmit={handleCreateBrand} style={{ marginBottom: 18 }}>
              <div className="form-group">
                <label className="form-label">Tên thương hiệu *</label>
                <input
                  type="text"
                  className="input"
                  required
                  value={brandForm.name}
                  onChange={(e) => setBrandForm({ ...brandForm, name: e.target.value })}
                />
              </div>
              <div className="form-group">
                <label className="form-label">Mô tả</label>
                <input
                  type="text"
                  className="input"
                  value={brandForm.description}
                  onChange={(e) => setBrandForm({ ...brandForm, description: e.target.value })}
                />
              </div>
              <button type="submit" className="btn btn-primary btn-sm">
                Thêm thương hiệu
              </button>
            </form>
            <ul style={{ margin: 0, paddingLeft: 18 }}>
              {brands.map((b) => (
                <li key={b.id} style={{ marginBottom: 6 }}>
                  <strong>{b.name}</strong> <span style={{ color: 'var(--text-muted)' }}>({b.slug})</span>
                </li>
              ))}
            </ul>
          </div>
        </div>
      )}

      {activeTab === 'coupons' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          <div className="card">
            <h2 className="card-title">Tạo mã giảm giá mới</h2>
            <form onSubmit={handleCreateCoupon}>
              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Mã giảm giá *</label>
                  <input
                    type="text"
                    className="input"
                    required
                    value={couponForm.code}
                    onChange={(e) => setCouponForm({ ...couponForm, code: e.target.value })}
                    placeholder="VD: SALE20"
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Loại giảm *</label>
                  <select
                    className="select"
                    value={couponForm.discountType}
                    onChange={(e) => setCouponForm({ ...couponForm, discountType: e.target.value })}
                  >
                    <option value="PERCENTAGE">Phần trăm (%)</option>
                    <option value="FIXED">Số tiền cố định (VNĐ)</option>
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label">Giá trị giảm *</label>
                  <input
                    type="number"
                    className="input"
                    required
                    min="1"
                    value={couponForm.discountValue}
                    onChange={(e) => setCouponForm({ ...couponForm, discountValue: e.target.value })}
                  />
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Đơn tối thiểu (VNĐ)</label>
                  <input
                    type="number"
                    className="input"
                    min="0"
                    value={couponForm.minOrderAmount}
                    onChange={(e) => setCouponForm({ ...couponForm, minOrderAmount: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Giảm tối đa (VNĐ)</label>
                  <input
                    type="number"
                    className="input"
                    min="0"
                    value={couponForm.maxDiscountAmount}
                    onChange={(e) =>
                      setCouponForm({ ...couponForm, maxDiscountAmount: e.target.value })
                    }
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Giới hạn lượt dùng</label>
                  <input
                    type="number"
                    className="input"
                    min="1"
                    value={couponForm.usageLimit}
                    onChange={(e) => setCouponForm({ ...couponForm, usageLimit: e.target.value })}
                  />
                </div>
              </div>

              <div className="form-group">
                <label className="form-label">Mô tả</label>
                <input
                  type="text"
                  className="input"
                  value={couponForm.description}
                  onChange={(e) => setCouponForm({ ...couponForm, description: e.target.value })}
                />
              </div>

              <button type="submit" className="btn btn-primary">
                Tạo mã giảm giá
              </button>
            </form>
          </div>

          <div className="card">
            <h2 className="card-title">Danh sách mã giảm giá ({coupons.length})</h2>
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr>
                    <th>Mã</th>
                    <th>Loại</th>
                    <th>Giá trị</th>
                    <th>Đơn tối thiểu</th>
                    <th>Đã dùng</th>
                    <th>Trạng thái</th>
                  </tr>
                </thead>
                <tbody>
                  {coupons.map((c) => (
                    <tr key={c.id}>
                      <td>
                        <strong>{c.code}</strong>
                      </td>
                      <td>{c.discountType === 'PERCENTAGE' ? 'Phần trăm' : 'Cố định'}</td>
                      <td>
                        {c.discountType === 'PERCENTAGE'
                          ? `${c.discountValue}%`
                          : formatVnd(c.discountValue)}
                      </td>
                      <td>{formatVnd(c.minOrderAmount)}</td>
                      <td>
                        {c.usedCount} / {c.usageLimit ?? '∞'}
                      </td>
                      <td>
                        <span className={`badge ${c.active ? 'badge-success' : 'badge-muted'}`}>
                          {c.active ? 'Hoạt động' : 'Tạm ngưng'}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {activeTab === 'reviews' && (
        <div className="card">
          <h2 className="card-title">Quản lý &amp; Phản hồi đánh giá ({reviews.length})</h2>
          {reviews.length === 0 ? (
            <div className="empty-state">Chưa có đánh giá sản phẩm nào.</div>
          ) : (
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr>
                    <th>SP #</th>
                    <th>Khách hàng</th>
                    <th>Sao</th>
                    <th>Nội dung đánh giá</th>
                    <th>Phản hồi QTV</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  {reviews.map((rev) => (
                    <tr key={rev.id}>
                      <td>#{rev.productId}</td>
                      <td>
                        <strong>{rev.reviewerName}</strong>
                        <div style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                          {formatDateTime(rev.createdAt)}
                        </div>
                      </td>
                      <td style={{ whiteSpace: 'nowrap', color: '#f59e0b', fontWeight: 800 }}>
                        {rev.rating} ★
                      </td>
                      <td style={{ maxWidth: 280, fontSize: '0.86rem' }}>{rev.comment}</td>
                      <td style={{ minWidth: 240 }}>
                        <div style={{ display: 'flex', gap: 6 }}>
                          <input
                            type="text"
                            className="input"
                            style={{ padding: '6px 8px', fontSize: '0.84rem' }}
                            placeholder="Nhập phản hồi của QTV..."
                            value={replyInputs[rev.id] ?? ''}
                            onChange={(e) =>
                              setReplyInputs({ ...replyInputs, [rev.id]: e.target.value })
                            }
                          />
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            onClick={() => handleReplyReview(rev.id)}
                          >
                            Gửi
                          </button>
                        </div>
                      </td>
                      <td>
                        <button
                          type="button"
                          className="btn btn-outline-danger btn-sm"
                          onClick={() => handleDeleteReview(rev.id)}
                        >
                          Xóa
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}
      {activeTab === 'chat' && (
        <div className="card">
          <div className="section-header" style={{ marginBottom: 14 }}>
            <h2 className="card-title" style={{ marginBottom: 0 }}>
              Hộp thư hỗ trợ khách hàng ({chatConvs.length})
            </h2>
            <button type="button" className="btn btn-secondary btn-sm" onClick={loadChatConvs}>
              Làm mới
            </button>
          </div>

          {chatConvs.length === 0 ? (
            <div className="empty-state">Chưa có tin nhắn nào từ khách hàng.</div>
          ) : (
            <div className="admin-chat-grid">
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                {chatConvs.map((conv) => (
                  <button
                    key={conv.customerId}
                    type="button"
                    className={`chat-conv-item${
                      selectedChatCustomer?.customerId === conv.customerId ? ' active' : ''
                    }`}
                    onClick={() => {
                      setSelectedChatCustomer(conv);
                      loadChatThread(conv.customerId);
                    }}
                  >
                    <div style={{ minWidth: 0 }}>
                      <div style={{ fontWeight: 700, fontSize: '0.88rem' }}>{conv.customerName}</div>
                      <div style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                        {conv.customerEmail || `KH #${conv.customerId}`}
                      </div>
                      <div
                        style={{
                          fontSize: '0.78rem',
                          color: 'var(--text-secondary)',
                          whiteSpace: 'nowrap',
                          overflow: 'hidden',
                          textOverflow: 'ellipsis',
                          maxWidth: 200,
                          marginTop: 2,
                        }}
                      >
                        {conv.lastMessage}
                      </div>
                    </div>
                    {conv.unreadCount > 0 && (
                      <span className="nav-pill" style={{ background: '#ef4444', color: '#fff' }}>
                        {conv.unreadCount}
                      </span>
                    )}
                  </button>
                ))}
              </div>

              <div
                style={{
                  border: '1px solid var(--border)',
                  borderRadius: 12,
                  display: 'flex',
                  flexDirection: 'column',
                  overflow: 'hidden',
                  minHeight: 420,
                }}
              >
                {!selectedChatCustomer ? (
                  <div className="empty-state" style={{ margin: 'auto' }}>
                    Chọn một khách hàng bên trái để xem và trả lời tin nhắn.
                  </div>
                ) : (
                  <>
                    <div
                      style={{
                        padding: '12px 14px',
                        background: 'var(--surface-alt)',
                        borderBottom: '1px solid var(--border)',
                        fontWeight: 700,
                      }}
                    >
                      {selectedChatCustomer.customerName}{' '}
                      <span style={{ fontWeight: 500, fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                        ({selectedChatCustomer.customerEmail || `KH #${selectedChatCustomer.customerId}`})
                      </span>
                    </div>
                    <div className="chat-body" style={{ maxHeight: 340 }}>
                      {chatMessages.map((m) => {
                        const isMine = m.senderRole === 'ADMIN';
                        return (
                          <div key={m.id} className={`chat-msg ${isMine ? 'mine' : 'other'}`}>
                            <div className="chat-bubble">{m.content}</div>
                            <div className="chat-msg-meta">
                              <span>{isMine ? 'QTV Shop Mini' : m.senderName}</span>
                              <span>· {formatDateTime(m.createdAt)}</span>
                            </div>
                          </div>
                        );
                      })}
                    </div>
                    <form className="chat-input-bar" onSubmit={handleSendAdminChat}>
                      <input
                        type="text"
                        placeholder="Nhập câu trả lời cho khách hàng..."
                        value={chatReplyText}
                        onChange={(e) => setChatReplyText(e.target.value)}
                      />
                      <button
                        type="submit"
                        className="btn btn-primary btn-sm"
                        style={{ borderRadius: 999, padding: '8px 16px' }}
                        disabled={!chatReplyText.trim()}
                      >
                        Gửi
                      </button>
                    </form>
                  </>
                )}
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
