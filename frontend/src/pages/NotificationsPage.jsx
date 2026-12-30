import React, { useEffect, useState, useCallback } from 'react';
import { api, formatDateTime } from '../api/client';

export default function NotificationsPage() {
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadNotifications = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/api/v1/notifications?page=0&size=30');
      setNotifications(data?.content || []);
      setUnreadCount(data?.unreadCount || 0);
    } catch (err) {
      setError(err.message || 'Không thể tải thông báo');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadNotifications();
  }, [loadNotifications]);

  const handleMarkRead = async (id) => {
    try {
      await api.patch(`/api/v1/notifications/${id}/read`);
      window.dispatchEvent(new CustomEvent('shopmini:notifications-updated'));
      await loadNotifications();
    } catch (err) {
      setError(err.message || 'Không thể đánh dấu đã đọc');
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await api.patch('/api/v1/notifications/read-all');
      window.dispatchEvent(new CustomEvent('shopmini:notifications-updated'));
      await loadNotifications();
    } catch (err) {
      setError(err.message || 'Không thể đánh dấu tất cả đã đọc');
    }
  };

  return (
    <div>
      <div className="section-header">
        <div>
          <h1>Thông báo</h1>
          <span style={{ color: 'var(--text-muted)', fontSize: '0.9rem' }}>
            Chưa đọc: <strong>{unreadCount}</strong>
          </span>
        </div>
        <div style={{ display: 'flex', gap: 8 }}>
          <button type="button" className="btn btn-secondary btn-sm" onClick={loadNotifications}>
            Làm mới
          </button>
          {unreadCount > 0 && (
            <button type="button" className="btn btn-primary btn-sm" onClick={handleMarkAllRead}>
              Đọc tất cả
            </button>
          )}
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <div className="empty-state">Đang tải thông báo...</div>
      ) : notifications.length === 0 ? (
        <div className="card empty-state">Chưa có thông báo nào.</div>
      ) : (
        <div>
          {notifications.map((n) => (
            <div key={n.id} className={`notif-item${n.isRead ? '' : ' unread'}`}>
              <div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4 }}>
                  <strong>{n.title}</strong>
                  {!n.isRead && <span className="badge badge-primary">Mới</span>}
                </div>
                <p style={{ margin: '0 0 6px', color: 'var(--text-muted)' }}>{n.message}</p>
                <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                  {formatDateTime(n.createdAt)} · Loại: {n.type}
                </div>
              </div>
              {!n.isRead && (
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => handleMarkRead(n.id)}
                >
                  Đánh dấu đã đọc
                </button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
