import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      await login(email.trim(), password);
      navigate('/');
    } catch (err) {
      setError(err.message || 'Đăng nhập thất bại');
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemo = (demoEmail, demoPass) => {
    setEmail(demoEmail);
    setPassword(demoPass);
    setError('');
  };

  return (
    <div className="card auth-box">
      <h1 style={{ marginTop: 0, marginBottom: 6 }}>Đăng nhập</h1>
      <p style={{ marginTop: 0, color: 'var(--text-muted)' }}>
        Chào mừng bạn quay trở lại Shop Mini
      </p>

      {error && <div className="alert alert-error">{error}</div>}

      <form onSubmit={handleSubmit}>
        <div className="form-group">
          <label className="form-label">Email</label>
          <input
            type="email"
            className="input"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="customer@shopmini.local"
          />
        </div>

        <div className="form-group">
          <label className="form-label">Mật khẩu</label>
          <input
            type="password"
            className="input"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="Nhập mật khẩu"
          />
        </div>

        <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={submitting}>
          {submitting ? 'Đang đăng nhập...' : 'Đăng nhập'}
        </button>
      </form>

      <div className="demo-box">
        <div style={{ fontWeight: 700, marginBottom: 8 }}>Tài khoản demo (nhấn để điền nhanh):</div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={() => fillDemo('customer@shopmini.local', 'Customer@123')}
          >
            Khách hàng: customer@shopmini.local / Customer@123
          </button>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={() => fillDemo('admin@shopmini.local', 'Admin@123')}
          >
            Quản trị viên: admin@shopmini.local / Admin@123
          </button>
        </div>
      </div>

      <p style={{ textAlign: 'center', marginBottom: 0, marginTop: 16, fontSize: '0.9rem' }}>
        Chưa có tài khoản?{' '}
        <Link to="/register" style={{ color: 'var(--primary)', fontWeight: 600 }}>
          Đăng ký ngay
        </Link>
      </p>
    </div>
  );
}
