import React, { useEffect, useState } from 'react';
import { api, FALLBACK_IMAGE } from '../api/client';

const DEFAULT_COMMITMENTS = [
  'Máy mới 100%, nguyên hộp chính hãng đầy đủ phụ kiện từ nhà sản xuất.',
  '1 ĐỔI 1 trong 30 ngày nếu có lỗi từ nhà sản xuất. Bảo hành chính hãng 12 tháng.',
  'Giá sản phẩm đã bao gồm thuế VAT, hỗ trợ xuất hóa đơn điện tử.',
];

const DEFAULT_PROMOTIONS = [
  'Nhập mã SHOPMINI10 giảm ngay 10% (tối đa 500.000 ₫ cho đơn từ 500.000 ₫).',
  'Nhập mã GIAM50K giảm trực tiếp 50.000 ₫ cho đơn hàng từ 300.000 ₫.',
  'Miễn phí giao hàng nhanh 2 giờ nội thành · Hỗ trợ trả góp 0%.',
];

function emptyForm() {
  return {
    name: '',
    description: '',
    categoryId: '',
    brandId: '',
    basePrice: '',
    thumbnailUrl: '',
    imageUrls: [''],
    specifications: [{ label: '', value: '' }],
    commitments: [...DEFAULT_COMMITMENTS],
    highlights: [''],
    promotions: [...DEFAULT_PROMOTIONS],
    variants: [
      {
        id: null,
        sku: '',
        variantName: 'Tiêu chuẩn',
        price: '',
        stockQuantity: '20',
        active: true,
      },
    ],
  };
}

export default function AdminProductEditor({
  categories,
  brands,
  editingProduct,
  onSaved,
  onCancelEdit,
  onError,
}) {
  const [form, setForm] = useState(emptyForm);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!editingProduct) {
      setForm(emptyForm());
      return;
    }
    setForm({
      name: editingProduct.name || '',
      description: editingProduct.description || '',
      categoryId: String(editingProduct.categoryId || ''),
      brandId: String(editingProduct.brandId || ''),
      basePrice: String(editingProduct.basePrice ?? ''),
      thumbnailUrl: editingProduct.thumbnailUrl || '',
      imageUrls:
        editingProduct.imageUrls && editingProduct.imageUrls.length > 0
          ? [...editingProduct.imageUrls]
          : [''],
      specifications:
        editingProduct.specifications && editingProduct.specifications.length > 0
          ? editingProduct.specifications.map((s) => ({ label: s.label || '', value: s.value || '' }))
          : [{ label: '', value: '' }],
      commitments:
        editingProduct.commitments && editingProduct.commitments.length > 0
          ? [...editingProduct.commitments]
          : [''],
      highlights:
        editingProduct.highlights && editingProduct.highlights.length > 0
          ? [...editingProduct.highlights]
          : [''],
      promotions:
        editingProduct.promotions && editingProduct.promotions.length > 0
          ? [...editingProduct.promotions]
          : [''],
      variants:
        editingProduct.variants && editingProduct.variants.length > 0
          ? editingProduct.variants.map((v) => ({
              id: v.id,
              sku: v.sku || '',
              variantName: v.variantName || '',
              price: String(v.price ?? ''),
              stockQuantity: String(v.stockQuantity ?? 0),
              active: v.active !== false,
            }))
          : [
              {
                id: null,
                sku: '',
                variantName: 'Tiêu chuẩn',
                price: String(editingProduct.basePrice ?? ''),
                stockQuantity: '20',
                active: true,
              },
            ],
    });
  }, [editingProduct]);

  const updateSpec = (idx, field, val) => {
    const next = form.specifications.map((row, i) => (i === idx ? { ...row, [field]: val } : row));
    setForm({ ...form, specifications: next });
  };

  const updateListField = (key, idx, val) => {
    const next = form[key].map((item, i) => (i === idx ? val : item));
    setForm({ ...form, [key]: next });
  };

  const addListItem = (key) => {
    setForm({ ...form, [key]: [...form[key], ''] });
  };

  const removeListItem = (key, idx) => {
    const next = form[key].filter((_, i) => i !== idx);
    setForm({ ...form, [key]: next.length > 0 ? next : [''] });
  };

  const updateVariant = (idx, field, val) => {
    const next = form.variants.map((v, i) => (i === idx ? { ...v, [field]: val } : v));
    setForm({ ...form, variants: next });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const basePrice = Number(form.basePrice);
      const payload = {
        categoryId: Number(form.categoryId),
        brandId: Number(form.brandId),
        name: form.name.trim(),
        description: form.description.trim(),
        basePrice,
        thumbnailUrl: form.thumbnailUrl.trim() || null,
        imageUrls: form.imageUrls.map((s) => s.trim()).filter(Boolean),
        active: true,
        specifications: form.specifications
          .filter((s) => s.label.trim() && s.value.trim())
          .map((s) => ({ label: s.label.trim(), value: s.value.trim() })),
        commitments: form.commitments.map((s) => s.trim()).filter(Boolean),
        highlights: form.highlights.map((s) => s.trim()).filter(Boolean),
        promotions: form.promotions.map((s) => s.trim()).filter(Boolean),
        variants: form.variants
          .filter((v) => v.sku.trim())
          .map((v) => ({
            id: v.id || null,
            sku: v.sku.trim(),
            variantName: v.variantName.trim() || 'Tiêu chuẩn',
            price: Number(v.price || basePrice),
            imageUrl: form.thumbnailUrl.trim() || null,
            stockQuantity: Number(v.stockQuantity || 0),
            active: v.active !== false,
          })),
      };

      if (editingProduct) {
        await api.put(`/api/v1/admin/products/${editingProduct.id}`, payload);
        onSaved(`Đã cập nhật sản phẩm "${payload.name}" (bao gồm thông số, cam kết & khuyến mãi)!`);
      } else {
        await api.post('/api/v1/admin/products', payload);
        setForm(emptyForm());
        onSaved(`Tạo sản phẩm mới "${payload.name}" thành công!`);
      }
    } catch (err) {
      onError(err, editingProduct ? 'Không thể cập nhật sản phẩm' : 'Không thể tạo sản phẩm');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="card">
      <div className="section-header" style={{ marginBottom: 14 }}>
        <h2 className="card-title" style={{ marginBottom: 0 }}>
          {editingProduct
            ? `Chỉnh sửa sản phẩm #${editingProduct.id}: ${editingProduct.name}`
            : 'Thêm sản phẩm mới (đầy đủ thông số & cam kết)'}
        </h2>
        {editingProduct && (
          <button type="button" className="btn btn-secondary btn-sm" onClick={onCancelEdit}>
            Hủy chỉnh sửa
          </button>
        )}
      </div>

      <form onSubmit={handleSubmit}>
        <div className="form-row">
          <div className="form-group">
            <label className="form-label">Tên sản phẩm *</label>
            <input
              type="text"
              className="input"
              required
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
            />
          </div>
          <div className="form-group">
            <label className="form-label">Danh mục *</label>
            <select
              className="select"
              required
              value={form.categoryId}
              onChange={(e) => setForm({ ...form, categoryId: e.target.value })}
            >
              <option value="">-- Chọn danh mục --</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>
          <div className="form-group">
            <label className="form-label">Thương hiệu *</label>
            <select
              className="select"
              required
              value={form.brandId}
              onChange={(e) => setForm({ ...form, brandId: e.target.value })}
            >
              <option value="">-- Chọn thương hiệu --</option>
              {brands.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.name}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="form-row">
          <div className="form-group">
            <label className="form-label">Giá cơ bản (VNĐ) *</label>
            <input
              type="number"
              className="input"
              required
              min="0"
              value={form.basePrice}
              onChange={(e) => setForm({ ...form, basePrice: e.target.value })}
            />
          </div>
          <div className="form-group">
            <label className="form-label">Ảnh đại diện (URL)</label>
            <input
              type="url"
              className="input"
              value={form.thumbnailUrl}
              onChange={(e) => setForm({ ...form, thumbnailUrl: e.target.value })}
              placeholder="https://images.unsplash.com/..."
            />
          </div>
        </div>

        <div className="form-group">
          <label className="form-label">Mô tả chi tiết</label>
          <textarea
            className="textarea"
            rows={2}
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
          />
        </div>

        {/* Thư viện nhiều ảnh sản phẩm */}
        <div className="admin-subbox">
          <div className="admin-subbox-head">
            <strong style={{ fontSize: '0.9rem' }}>
              🖼 Thư viện ảnh sản phẩm ({form.imageUrls.filter((u) => u.trim()).length} ảnh phụ)
            </strong>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => addListItem('imageUrls')}
            >
              + Thêm ảnh
            </button>
          </div>
          {form.imageUrls.map((url, idx) => (
            <div key={idx} className="admin-img-row">
              <div className="admin-img-preview">
                <img
                  src={url.trim() || FALLBACK_IMAGE}
                  alt={`Preview ${idx + 1}`}
                  onError={(e) => {
                    e.currentTarget.onerror = null;
                    e.currentTarget.src = FALLBACK_IMAGE;
                  }}
                />
              </div>
              <input
                type="url"
                className="input"
                placeholder={`Link ảnh sản phẩm #${idx + 1} (https://...)`}
                value={url}
                onChange={(e) => updateListField('imageUrls', idx, e.target.value)}
              />
              <button
                type="button"
                className="btn btn-outline-danger btn-sm"
                onClick={() => removeListItem('imageUrls', idx)}
              >
                ✕
              </button>
            </div>
          ))}
        </div>

        {/* Biến thể */}
        <div className="admin-subbox">
          <div className="admin-subbox-head">
            <strong style={{ fontSize: '0.9rem' }}>Phiên bản / Biến thể ({form.variants.length})</strong>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() =>
                setForm({
                  ...form,
                  variants: [
                    ...form.variants,
                    { id: null, sku: '', variantName: '', price: form.basePrice, stockQuantity: '20', active: true },
                  ],
                })
              }
            >
              + Thêm biến thể
            </button>
          </div>
          {form.variants.map((v, idx) => (
            <div key={idx} className="form-row" style={{ marginBottom: 8 }}>
              <input
                type="text"
                className="input"
                required
                placeholder="SKU *"
                value={v.sku}
                onChange={(e) => updateVariant(idx, 'sku', e.target.value)}
              />
              <input
                type="text"
                className="input"
                required
                placeholder="Tên phiên bản (VD: 256GB - Đen) *"
                value={v.variantName}
                onChange={(e) => updateVariant(idx, 'variantName', e.target.value)}
              />
              <input
                type="number"
                className="input"
                min="0"
                placeholder="Giá (VNĐ)"
                value={v.price}
                onChange={(e) => updateVariant(idx, 'price', e.target.value)}
              />
              <div style={{ display: 'flex', gap: 6 }}>
                <input
                  type="number"
                  className="input"
                  required
                  min="0"
                  placeholder="Tồn kho"
                  value={v.stockQuantity}
                  onChange={(e) => updateVariant(idx, 'stockQuantity', e.target.value)}
                />
                {!v.id && form.variants.length > 1 && (
                  <button
                    type="button"
                    className="btn btn-outline-danger btn-sm"
                    onClick={() =>
                      setForm({ ...form, variants: form.variants.filter((_, i) => i !== idx) })
                    }
                  >
                    ✕
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>

        {/* Thông số kỹ thuật */}
        <div className="admin-subbox">
          <div className="admin-subbox-head">
            <strong style={{ fontSize: '0.9rem' }}>Thông số kỹ thuật</strong>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() =>
                setForm({ ...form, specifications: [...form.specifications, { label: '', value: '' }] })
              }
            >
              + Thêm thông số
            </button>
          </div>
          {form.specifications.map((spec, idx) => (
            <div key={idx} className="admin-kv-row">
              <input
                type="text"
                className="input"
                placeholder="Tên thông số (VD: Màn hình, Chipset, Pin...)"
                value={spec.label}
                onChange={(e) => updateSpec(idx, 'label', e.target.value)}
              />
              <input
                type="text"
                className="input"
                placeholder="Giá trị (VD: 6.9 inch Super Retina XDR 120Hz)"
                value={spec.value}
                onChange={(e) => updateSpec(idx, 'value', e.target.value)}
              />
              <button
                type="button"
                className="btn btn-outline-danger btn-sm"
                onClick={() => {
                  const next = form.specifications.filter((_, i) => i !== idx);
                  setForm({
                    ...form,
                    specifications: next.length > 0 ? next : [{ label: '', value: '' }],
                  });
                }}
              >
                ✕
              </button>
            </div>
          ))}
        </div>

        {/* Tính năng nổi bật */}
        <div className="admin-subbox">
          <div className="admin-subbox-head">
            <strong style={{ fontSize: '0.9rem' }}>★ Tính năng nổi bật</strong>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => addListItem('highlights')}
            >
              + Thêm tính năng
            </button>
          </div>
          {form.highlights.map((item, idx) => (
            <div key={idx} className="admin-list-row">
              <input
                type="text"
                className="input"
                placeholder="VD: Chip A18 Pro 3nm hiệu năng vượt trội..."
                value={item}
                onChange={(e) => updateListField('highlights', idx, e.target.value)}
              />
              <button
                type="button"
                className="btn btn-outline-danger btn-sm"
                onClick={() => removeListItem('highlights', idx)}
              >
                ✕
              </button>
            </div>
          ))}
        </div>

        {/* Cam kết sản phẩm */}
        <div className="admin-subbox">
          <div className="admin-subbox-head">
            <strong style={{ fontSize: '0.9rem' }}>🛡 Cam kết sản phẩm (hiện dạng lưới 2×2)</strong>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => addListItem('commitments')}
            >
              + Thêm cam kết
            </button>
          </div>
          {form.commitments.map((item, idx) => (
            <div key={idx} className="admin-list-row">
              <input
                type="text"
                className="input"
                placeholder="VD: 1 đổi 1 trong 30 ngày nếu lỗi nhà sản xuất..."
                value={item}
                onChange={(e) => updateListField('commitments', idx, e.target.value)}
              />
              <button
                type="button"
                className="btn btn-outline-danger btn-sm"
                onClick={() => removeListItem('commitments', idx)}
              >
                ✕
              </button>
            </div>
          ))}
        </div>

        {/* Khuyến mãi đi kèm */}
        <div className="admin-subbox">
          <div className="admin-subbox-head">
            <strong style={{ fontSize: '0.9rem' }}>🎁 Khuyến mãi đi kèm</strong>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => addListItem('promotions')}
            >
              + Thêm khuyến mãi
            </button>
          </div>
          {form.promotions.map((item, idx) => (
            <div key={idx} className="admin-list-row">
              <input
                type="text"
                className="input"
                placeholder="VD: Nhập mã SHOPMINI10 giảm ngay 10%..."
                value={item}
                onChange={(e) => updateListField('promotions', idx, e.target.value)}
              />
              <button
                type="button"
                className="btn btn-outline-danger btn-sm"
                onClick={() => removeListItem('promotions', idx)}
              >
                ✕
              </button>
            </div>
          ))}
        </div>

        <div style={{ display: 'flex', gap: 10 }}>
          <button type="submit" className="btn btn-primary" disabled={saving}>
            {saving
              ? 'Đang lưu...'
              : editingProduct
                ? 'Lưu thay đổi sản phẩm'
                : 'Tạo sản phẩm mới'}
          </button>
          {editingProduct && (
            <button type="button" className="btn btn-secondary" onClick={onCancelEdit}>
              Hủy
            </button>
          )}
        </div>
      </form>
    </div>
  );
}
