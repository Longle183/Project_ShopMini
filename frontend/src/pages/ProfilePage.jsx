import React, { useEffect, useState, useCallback } from 'react';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function ProfilePage() {
  const { user, setUser } = useAuth();

  const [fullName, setFullName] = useState(user?.fullName || '');
  const [phone, setPhone] = useState(user?.phone || '');
  const [profileMsg, setProfileMsg] = useState('');
  const [profileErr, setProfileErr] = useState('');

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [pwMsg, setPwMsg] = useState('');
  const [pwErr, setPwErr] = useState('');

  const [addresses, setAddresses] = useState([]);
  const [addrForm, setAddrForm] = useState({
    recipientName: user?.fullName || '',
    phone: user?.phone || '',
    street: '',
    ward: '',
    district: '',
    city: '',
    isDefault: false,
  });
  const [addrMsg, setAddrMsg] = useState('');
  const [addrErr, setAddrErr] = useState('');

  const loadAddresses = useCallback(async () => {
    try {
      const { data } = await api.get('/api/v1/addresses');
      setAddresses(data || []);
    } catch {
      // ignore
    }
  }, []);

  useEffect(() => {
    loadAddresses();
  }, [loadAddresses]);

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setProfileMsg('');
    setProfileErr('');
    try {
      const { data } = await api.put('/api/v1/users/me', {
        fullName: fullName.trim(),
        phone: phone.trim(),
      });
      setUser(data);
      setProfileMsg('Cập nhật hồ sơ thành công!');
    } catch (err) {
      setProfileErr(err.message || 'Không thể cập nhật hồ sơ');
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    setPwMsg('');
    setPwErr('');
    try {
      await api.put('/api/v1/users/me/password', {
        currentPassword,
        newPassword,
      });
      setCurrentPassword('');
      setNewPassword('');
      setPwMsg('Đổi mật khẩu thành công!');
    } catch (err) {
      setPwErr(err.message || 'Không thể đổi mật khẩu');
    }
  };

  const handleAddAddress = async (e) => {
    e.preventDefault();
    setAddrMsg('');
    setAddrErr('');
    try {
      await api.post('/api/v1/addresses', {
        recipientName: addrForm.recipientName.trim(),
        phone: addrForm.phone.trim(),
        street: addrForm.street.trim(),
        ward: addrForm.ward.trim(),
        district: addrForm.district.trim(),
        city: addrForm.city.trim(),
        isDefault: addrForm.isDefault,
      });
      setAddrForm({
        recipientName: user?.fullName || '',
        phone: user?.phone || '',
        street: '',
        ward: '',
        district: '',
        city: '',
        isDefault: false,
      });
      setAddrMsg('Đã thêm địa chỉ giao hàng mới!');
      await loadAddresses();
    } catch (err) {
      setAddrErr(err.message || 'Không thể thêm địa chỉ');
    }
  };

  const handleDeleteAddress = async (id) => {
    setAddrErr('');
    try {
      await api.delete(`/api/v1/addresses/${id}`);
      await loadAddresses();
    } catch (err) {
      setAddrErr(err.message || 'Không thể xóa địa chỉ');
    }
  };

  return (
    <div>
      <div className="section-header">
        <h1>Tài khoản của tôi</h1>
        <span className="badge badge-primary">Vai trò: {user?.role}</span>
      </div>

      <div className="two-col" style={{ marginBottom: 24 }}>
        <div className="card">
          <h2 className="card-title">Thông tin cá nhân</h2>
          {profileMsg && <div className="alert alert-success">{profileMsg}</div>}
          {profileErr && <div className="alert alert-error">{profileErr}</div>}

          <form onSubmit={handleSaveProfile}>
            <div className="form-group">
              <label className="form-label">Email</label>
              <input type="email" className="input" value={user?.email || ''} disabled />
            </div>
            <div className="form-group">
              <label className="form-label">Họ và tên *</label>
              <input
                type="text"
                className="input"
                required
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Số điện thoại</label>
              <input
                type="text"
                className="input"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
              />
            </div>
            <button type="submit" className="btn btn-primary">
              Lưu thay đổi
            </button>
          </form>
        </div>

        <div className="card">
          <h2 className="card-title">Đổi mật khẩu</h2>
          {pwMsg && <div className="alert alert-success">{pwMsg}</div>}
          {pwErr && <div className="alert alert-error">{pwErr}</div>}

          <form onSubmit={handleChangePassword}>
            <div className="form-group">
              <label className="form-label">Mật khẩu hiện tại *</label>
              <input
                type="password"
                className="input"
                required
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Mật khẩu mới *</label>
              <input
                type="password"
                className="input"
                required
                minLength={6}
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
              />
            </div>
            <button type="submit" className="btn btn-secondary">
              Cập nhật mật khẩu
            </button>
          </form>
        </div>
      </div>

      <div className="card">
        <h2 className="card-title">Sổ địa chỉ giao hàng</h2>
        {addrMsg && <div className="alert alert-success">{addrMsg}</div>}
        {addrErr && <div className="alert alert-error">{addrErr}</div>}

        {addresses.length === 0 ? (
          <p style={{ color: 'var(--text-muted)' }}>Bạn chưa lưu địa chỉ giao hàng nào.</p>
        ) : (
          <div style={{ display: 'grid', gap: 10, marginBottom: 20 }}>
            {addresses.map((addr) => (
              <div
                key={addr.id}
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  gap: 12,
                  padding: 12,
                  border: '1px solid var(--border)',
                  borderRadius: 8,
                }}
              >
                <div>
                  <div>
                    <strong>{addr.recipientName}</strong> ({addr.phone}){' '}
                    {addr.isDefault && <span className="badge badge-success">Mặc định</span>}
                  </div>
                  <div style={{ fontSize: '0.88rem', color: 'var(--text-muted)' }}>
                    {[addr.street, addr.ward, addr.district, addr.city].filter(Boolean).join(', ')}
                  </div>
                </div>
                <button
                  type="button"
                  className="btn btn-outline-danger btn-sm"
                  onClick={() => handleDeleteAddress(addr.id)}
                >
                  Xóa
                </button>
              </div>
            ))}
          </div>
        )}

        <h3 style={{ fontSize: '1rem', marginBottom: 12 }}>Thêm địa chỉ mới</h3>
        <form onSubmit={handleAddAddress}>
          <div className="form-row">
            <div className="form-group">
              <label className="form-label">Tên người nhận *</label>
              <input
                type="text"
                className="input"
                required
                value={addrForm.recipientName}
                onChange={(e) => setAddrForm({ ...addrForm, recipientName: e.target.value })}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Số điện thoại *</label>
              <input
                type="text"
                className="input"
                required
                value={addrForm.phone}
                onChange={(e) => setAddrForm({ ...addrForm, phone: e.target.value })}
              />
            </div>
          </div>

          <div className="form-row">
            <div className="form-group">
              <label className="form-label">Số nhà, đường *</label>
              <input
                type="text"
                className="input"
                required
                value={addrForm.street}
                onChange={(e) => setAddrForm({ ...addrForm, street: e.target.value })}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Phường/Xã</label>
              <input
                type="text"
                className="input"
                value={addrForm.ward}
                onChange={(e) => setAddrForm({ ...addrForm, ward: e.target.value })}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Quận/Huyện</label>
              <input
                type="text"
                className="input"
                value={addrForm.district}
                onChange={(e) => setAddrForm({ ...addrForm, district: e.target.value })}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Tỉnh/Thành phố *</label>
              <input
                type="text"
                className="input"
                required
                value={addrForm.city}
                onChange={(e) => setAddrForm({ ...addrForm, city: e.target.value })}
              />
            </div>
          </div>

          <label style={{ display: 'inline-flex', alignItems: 'center', gap: 8, marginBottom: 14 }}>
            <input
              type="checkbox"
              checked={addrForm.isDefault}
              onChange={(e) => setAddrForm({ ...addrForm, isDefault: e.target.checked })}
            />
            Đặt làm địa chỉ mặc định
          </label>

          <div>
            <button type="submit" className="btn btn-primary">
              Thêm địa chỉ
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
