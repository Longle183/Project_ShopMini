import React, { useEffect, useRef, useState } from 'react';
import { Link, NavLink, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { api } from '../api/client';

export default function Navbar() {
  const { user, isAdmin, logout } = useAuth();
  const { cart } = useCart();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [unreadCount, setUnreadCount] = useState(0);
  const [categories, setCategories] = useState([]);
  const [catOpen, setCatOpen] = useState(false);
  const [query, setQuery] = useState(searchParams.get('keyword') || '');
  const dropdownRef = useRef(null);

  useEffect(() => {
    setQuery(searchParams.get('keyword') || '');
  }, [searchParams]);

  useEffect(() => {
    api
      .get('/api/v1/categories', { skipAuth: true })
      .then((res) => setCategories(res.data || []))
      .catch(() => {});
  }, []);

  useEffect(() => {
    const handleOutside = (e) => {
      if (dropdownRef.current && !dropdownRef.current.contains(e.target)) {
        setCatOpen(false);
      }
    };
    document.addEventListener('mousedown', handleOutside);
    return () => document.removeEventListener('mousedown', handleOutside);
  }, []);

  useEffect(() => {
    let active = true;
    async function loadUnread() {
      if (!user) {
        setUnreadCount(0);
        return;
      }
      try {
        const { data } = await api.get('/api/v1/notifications?page=0&size=1');
        if (active) setUnreadCount(data?.unreadCount || 0);
      } catch {
        // ignore notification polling error
      }
    }
    loadUnread();
    const timer = user ? setInterval(loadUnread, 15000) : null;
    const handleRefresh = () => loadUnread();
    window.addEventListener('shopmini:notifications-updated', handleRefresh);
    return () => {
      active = false;
      if (timer) clearInterval(timer);
      window.removeEventListener('shopmini:notifications-updated', handleRefresh);
    };
  }, [user]);

  const handleSearch = (e) => {
    e.preventDefault();
    const trimmed = query.trim();
    if (trimmed) {
      navigate(`/?keyword=${encodeURIComponent(trimmed)}`);
    } else {
      navigate('/');
    }
  };

  const handleSelectCategory = (catId) => {
    setCatOpen(false);
    if (catId) {
      navigate(`/?categoryId=${catId}`);
    } else {
      navigate('/');
    }
  };

  const handleLogout = async () => {
    await logout();
    navigate('/');
  };

  return (
    <>
      <div className="top-promo-bar">
        <div className="container top-promo-inner">
          <span className="top-promo-dot" />
          <span>HOT SALE CUỐI TUẦN — Nhập mã SHOPMINI10 giảm ngay 10% · GIAM50K giảm 50.000 ₫</span>
          <span className="top-promo-dot" />
        </div>
      </div>

      <header className="site-header">
        <div className="usp-strip">
          <div className="container usp-strip-inner">
            <div className="usp-items">
              <span className="usp-item">✓ Sản phẩm Chính hãng - Xuất VAT đầy đủ</span>
              <span className="usp-item">⚡ Giao nhanh 2 giờ - Miễn phí đơn từ 300k</span>
              <span className="usp-item">↺ Đổi trả dễ dàng trong 30 ngày</span>
            </div>
            <div className="usp-links">
              <Link to="/orders" className="usp-link">
                Tra cứu đơn hàng
              </Link>
              <span>|</span>
              <span>Hotline: 1800 2099</span>
            </div>
          </div>
        </div>

        <div className="container header-main">
          <Link to="/" className="brand-logo">
            <span className="brand-badge">SM</span>
            <span>Shop Mini</span>
          </Link>

          <div className="cat-dropdown-wrap" ref={dropdownRef}>
            <button
              type="button"
              className={`header-pill-btn${catOpen ? ' active' : ''}`}
              onClick={() => setCatOpen((prev) => !prev)}
            >
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2">
                <rect x="3" y="3" width="7" height="7" rx="1" />
                <rect x="14" y="3" width="7" height="7" rx="1" />
                <rect x="3" y="14" width="7" height="7" rx="1" />
                <rect x="14" y="14" width="7" height="7" rx="1" />
              </svg>
              <span>Danh mục</span>
            </button>

            {catOpen && (
              <div className="cat-dropdown-menu">
                <button
                  type="button"
                  className="cat-dropdown-item"
                  onClick={() => handleSelectCategory('')}
                >
                  <span>Tất cả sản phẩm</span>
                  <span>›</span>
                </button>
                {categories.map((cat) => (
                  <button
                    key={cat.id}
                    type="button"
                    className="cat-dropdown-item"
                    onClick={() => handleSelectCategory(cat.id)}
                  >
                    <span>{cat.name}</span>
                    <span>›</span>
                  </button>
                ))}
              </div>
            )}
          </div>

          <form className="header-search" onSubmit={handleSearch}>
            <span className="header-search-icon" aria-hidden="true">
              <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2">
                <circle cx="11" cy="11" r="8" />
                <path d="m21 21-4.3-4.3" />
              </svg>
            </span>
            <input
              id="header-search-input"
              name="keyword"
              type="text"
              placeholder="Bạn muốn mua gì hôm nay? (iPhone, MacBook, Sony...)"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
            <button type="submit" className="header-search-btn">
              Tìm
            </button>
          </form>

          <nav className="header-actions">
            {user ? (
              <>
                <NavLink
                  to="/cart"
                  className={({ isActive }) => `header-pill-btn${isActive ? ' active' : ''}`}
                >
                  <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2">
                    <circle cx="9" cy="21" r="1" />
                    <circle cx="20" cy="21" r="1" />
                    <path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6" />
                  </svg>
                  <span className="hide-xs">Giỏ hàng</span>
                  {cart.totalItems > 0 && <span className="nav-pill">{cart.totalItems}</span>}
                </NavLink>

                <NavLink
                  to="/notifications"
                  className={({ isActive }) => `header-pill-btn${isActive ? ' active' : ''}`}
                >
                  <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2">
                    <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9" />
                    <path d="M13.73 21a2 2 0 0 1-3.46 0" />
                  </svg>
                  <span className="hide-xs">Thông báo</span>
                  {unreadCount > 0 && <span className="nav-pill nav-pill-danger">{unreadCount}</span>}
                </NavLink>

                {isAdmin && (
                  <NavLink
                    to="/admin"
                    className={({ isActive }) => `header-pill-btn${isActive ? ' active' : ''}`}
                  >
                    <span>Quản trị</span>
                  </NavLink>
                )}

                <NavLink
                  to="/profile"
                  className={({ isActive }) => `header-pill-btn${isActive ? ' active' : ''}`}
                >
                  <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2">
                    <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" />
                    <circle cx="12" cy="7" r="4" />
                  </svg>
                  <span>{user.fullName?.split(' ').slice(-1)[0] || 'Tài khoản'}</span>
                </NavLink>

                <button type="button" className="header-pill-btn" onClick={handleLogout}>
                  Thoát
                </button>
              </>
            ) : (
              <>
                <NavLink
                  to="/login"
                  className={({ isActive }) => `header-pill-btn${isActive ? ' active' : ''}`}
                >
                  <span>Đăng nhập</span>
                </NavLink>
                <Link
                  to="/register"
                  className="header-pill-btn"
                  style={{ background: '#fff', color: 'var(--primary)' }}
                >
                  Đăng ký
                </Link>
              </>
            )}
          </nav>
        </div>
      </header>
    </>
  );
}
