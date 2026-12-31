import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, formatDateTime } from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function ChatWidget() {
  const { user, isAdmin } = useAuth();
  const [open, setOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);

  // Customer chat state
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  // Admin compact inbox state
  const [conversations, setConversations] = useState([]);
  const [activeCustomerId, setActiveCustomerId] = useState(null);
  const bottomRef = useRef(null);

  const loadUnread = useCallback(async () => {
    if (!user) {
      setUnreadCount(0);
      return;
    }
    try {
      const { data } = await api.get('/api/v1/notifications/chat/unread-count');
      setUnreadCount(Number(data?.unreadCount || 0));
    } catch {
      // ignore transient poll errors
    }
  }, [user]);

  const loadCustomerThread = useCallback(async () => {
    if (!user || isAdmin) return;
    try {
      const { data } = await api.get('/api/v1/notifications/chat/messages');
      setMessages(data || []);
      setUnreadCount(0);
    } catch {
      // ignore
    }
  }, [user, isAdmin]);

  const loadAdminConversations = useCallback(async () => {
    if (!user || !isAdmin) return;
    try {
      const { data } = await api.get('/api/v1/notifications/chat/admin/conversations');
      setConversations(data || []);
    } catch {
      // ignore
    }
  }, [user, isAdmin]);

  const loadAdminThread = useCallback(
    async (customerId) => {
      if (!user || !isAdmin || !customerId) return;
      try {
        const { data } = await api.get(
          `/api/v1/notifications/chat/admin/conversations/${customerId}`
        );
        setMessages(data || []);
        loadUnread();
        loadAdminConversations();
      } catch {
        // ignore
      }
    },
    [user, isAdmin, loadUnread, loadAdminConversations]
  );

  useEffect(() => {
    loadUnread();
    if (!user) return;
    const timer = setInterval(loadUnread, 15000);
    return () => clearInterval(timer);
  }, [user, loadUnread]);

  useEffect(() => {
    if (!open || !user) return;
    if (isAdmin) {
      if (activeCustomerId) {
        loadAdminThread(activeCustomerId);
      } else {
        loadAdminConversations();
      }
    } else {
      loadCustomerThread();
    }
    const poll = setInterval(() => {
      if (isAdmin) {
        if (activeCustomerId) loadAdminThread(activeCustomerId);
        else loadAdminConversations();
      } else {
        loadCustomerThread();
      }
    }, 4000);
    return () => clearInterval(poll);
  }, [open, user, isAdmin, activeCustomerId, loadCustomerThread, loadAdminConversations, loadAdminThread]);

  useEffect(() => {
    if (open && bottomRef.current) {
      bottomRef.current.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, open]);

  const handleSend = async (e) => {
    e.preventDefault();
    const content = input.trim();
    if (!content || sending) return;
    setSending(true);
    setError('');
    try {
      if (isAdmin && activeCustomerId) {
        await api.post(`/api/v1/notifications/chat/admin/conversations/${activeCustomerId}/reply`, {
          content,
          senderName: user?.fullName || 'Quản trị viên Shop Mini',
        });
        setInput('');
        await loadAdminThread(activeCustomerId);
      } else if (!isAdmin) {
        await api.post('/api/v1/notifications/chat/messages', {
          content,
          senderName: user?.fullName || undefined,
        });
        setInput('');
        await loadCustomerThread();
      }
    } catch (err) {
      setError(err.message || 'Không thể gửi tin nhắn');
    } finally {
      setSending(false);
    }
  };

  const activeConv = conversations.find((c) => c.customerId === activeCustomerId);

  return (
    <>
      {open && (
        <div className="chat-drawer" role="dialog" aria-label="Hỗ trợ trực tuyến Shop Mini">
          <div className="chat-header">
            <div className="chat-header-title">
              {isAdmin && activeCustomerId && (
                <button
                  type="button"
                  className="chat-close-btn"
                  style={{ marginRight: 2 }}
                  onClick={() => {
                    setActiveCustomerId(null);
                    setMessages([]);
                  }}
                  title="Quay lại danh sách"
                >
                  ←
                </button>
              )}
              <span className="chat-online-dot" />
              <div>
                <div>
                  {isAdmin
                    ? activeConv
                      ? activeConv.customerName
                      : 'Hộp thư Khách hàng (QTV)'
                    : 'Hỗ trợ trực tuyến · QTV'}
                </div>
                <div style={{ fontSize: '0.7rem', fontWeight: 500, opacity: 0.88 }}>
                  {isAdmin ? 'Phản hồi khách hàng trực tiếp' : 'Shop Mini luôn sẵn sàng hỗ trợ'}
                </div>
              </div>
            </div>
            <button
              type="button"
              className="chat-close-btn"
              onClick={() => setOpen(false)}
              aria-label="Đóng khung chat"
            >
              ✕
            </button>
          </div>

          {!user ? (
            <div className="chat-body" style={{ justifyContent: 'center', alignItems: 'center', textAlign: 'center' }}>
              <div style={{ fontSize: '2rem' }}>💬</div>
              <strong style={{ fontSize: '0.96rem' }}>Nhắn tin trực tiếp với QTV Shop Mini</strong>
              <p style={{ margin: '4px 0 12px', fontSize: '0.84rem', color: 'var(--text-muted)' }}>
                Đăng nhập để hỏi tư vấn sản phẩm, bảo hành hoặc kiểm tra đơn hàng ngay nhé!
              </p>
              <Link to="/login" className="btn btn-primary btn-sm" onClick={() => setOpen(false)}>
                Đăng nhập ngay
              </Link>
            </div>
          ) : isAdmin && !activeCustomerId ? (
            <div className="chat-body">
              {conversations.length === 0 ? (
                <div className="empty-state" style={{ padding: '32px 10px', fontSize: '0.86rem' }}>
                  Chưa có khách hàng nào nhắn tin.
                </div>
              ) : (
                conversations.map((conv) => (
                  <button
                    key={conv.customerId}
                    type="button"
                    className="chat-conv-item"
                    onClick={() => setActiveCustomerId(conv.customerId)}
                  >
                    <div style={{ minWidth: 0 }}>
                      <div style={{ fontWeight: 700, fontSize: '0.88rem' }}>{conv.customerName}</div>
                      <div
                        style={{
                          fontSize: '0.78rem',
                          color: 'var(--text-muted)',
                          whiteSpace: 'nowrap',
                          overflow: 'hidden',
                          textOverflow: 'ellipsis',
                          maxWidth: 230,
                        }}
                      >
                        {conv.lastSenderRole === 'ADMIN' ? 'QTV: ' : ''}
                        {conv.lastMessage}
                      </div>
                    </div>
                    {conv.unreadCount > 0 && (
                      <span className="nav-pill" style={{ background: '#ef4444', color: '#fff' }}>
                        {conv.unreadCount}
                      </span>
                    )}
                  </button>
                ))
              )}
            </div>
          ) : (
            <>
              <div className="chat-body">
                {!isAdmin && (
                  <div className="chat-msg other">
                    <div className="chat-bubble">
                      Xin chào <strong>{user.fullName || 'bạn'}</strong>! 👋 Bạn cần tư vấn sản phẩm hay hỗ trợ đơn hàng nào ạ? Hãy nhắn cho QTV Shop Mini nhé!
                    </div>
                    <div className="chat-msg-meta">
                      <span>Quản trị viên</span>
                      <span className="review-qtv-badge" style={{ marginLeft: 0 }}>QTV</span>
                    </div>
                  </div>
                )}

                {messages.map((m) => {
                  const isMine = isAdmin ? m.senderRole === 'ADMIN' : m.senderRole === 'CUSTOMER';
                  return (
                    <div key={m.id} className={`chat-msg ${isMine ? 'mine' : 'other'}`}>
                      <div className="chat-bubble">{m.content}</div>
                      <div className="chat-msg-meta">
                        <span>{m.senderRole === 'ADMIN' ? 'QTV Shop Mini' : m.senderName}</span>
                        {m.senderRole === 'ADMIN' && (
                          <span className="review-qtv-badge" style={{ marginLeft: 0 }}>QTV</span>
                        )}
                        <span>· {formatDateTime(m.createdAt)}</span>
                      </div>
                    </div>
                  );
                })}
                {error && <div className="alert alert-error" style={{ padding: '8px 10px', fontSize: '0.8rem' }}>{error}</div>}
                <div ref={bottomRef} />
              </div>

              <form className="chat-input-bar" onSubmit={handleSend}>
                <input
                  type="text"
                  placeholder={isAdmin ? 'Nhập phản hồi QTV...' : 'Nhập tin nhắn cho QTV...'}
                  value={input}
                  onChange={(e) => setInput(e.target.value)}
                  disabled={sending}
                />
                <button
                  type="submit"
                  className="btn btn-primary btn-sm"
                  style={{ borderRadius: 999, padding: '8px 14px' }}
                  disabled={sending || !input.trim()}
                >
                  Gửi
                </button>
              </form>
            </>
          )}
        </div>
      )}

      <button
        type="button"
        className="chat-fab"
        onClick={() => setOpen((prev) => !prev)}
        aria-label="Mở chat với Quản trị viên"
        title={isAdmin ? 'Tin nhắn khách hàng' : 'Chat với QTV Shop Mini'}
      >
        {open ? (
          <span style={{ fontSize: '1.25rem', fontWeight: 800 }}>✕</span>
        ) : (
          <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.1">
            <path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z" />
          </svg>
        )}
        {!open && unreadCount > 0 && <span className="chat-fab-badge">{unreadCount}</span>}
      </button>
    </>
  );
}
