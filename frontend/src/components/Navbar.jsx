import React, { useEffect, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { api } from '../api/client';

export default function Navbar() {
  const { user, isAdmin, logout } = useAuth();
  const { cart } = useCart();
  const navigate = useNavigate();
  const [unreadCount, setUnreadCount] = useState(0);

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

  const handleLogout = async () => {
    await logout();
    navigate('/');
  };

  return (
    <header className="navbar">
      <div className="container navbar-inner">
        <Link to="/" className="brand-logo">
          <span className="brand-badge">SM</span>
          <span>Shop Mini</span>
        </Link>

        <nav className="nav-links">
          <NavLink to="/" end className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}>
            Sản phẩm
          </NavLink>

          {user ? (
            <>
              <NavLink to="/cart" className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}>
                Giỏ hàng
                {cart.totalItems > 0 && <span className="nav-pill">{cart.totalItems}</span>}
              </NavLink>
              <NavLink to="/orders" className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}>
                Đơn hàng
              </NavLink>
              <NavLink
                to="/notifications"
                className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}
              >
                Thông báo
                {unreadCount > 0 && <span className="nav-pill nav-pill-danger">{unreadCount}</span>}
              </NavLink>
              {isAdmin && (
                <NavLink to="/admin" className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}>
                  Quản trị
                </NavLink>
              )}
              <NavLink to="/profile" className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}>
                {user.fullName || user.email}
              </NavLink>
              <button type="button" className="btn btn-secondary btn-sm" onClick={handleLogout}>
                Đăng xuất
              </button>
            </>
          ) : (
            <>
              <NavLink to="/login" className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}>
                Đăng nhập
              </NavLink>
              <Link to="/register" className="btn btn-primary btn-sm">
                Đăng ký
              </Link>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
