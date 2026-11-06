'use client';

import { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { ArrowLeft, Bell, CheckCheck, Clock3, RefreshCw } from 'lucide-react';
import { api } from '@/lib/api';
import { useAppSelector } from '@/store/hooks';

interface InboxNotification {
  id: number;
  type: string;
  title: string;
  message: string;
  relatedType: string | null;
  relatedId: string | null;
  readAt: string | null;
  createdAt: string;
}

const getTarget = (notification: InboxNotification, role?: string) => {
  if (!notification.relatedId) return null;
  const isAdmin = role === 'ADMIN' || role === 'SUPER_ADMIN';
  if (notification.relatedType === 'ORDER') {
    return isAdmin ? '/admin/orders' : role === 'SELLER' ? '/seller/orders' : `/orders/${notification.relatedId}`;
  }
  if (notification.relatedType === 'PRODUCT') return isAdmin ? '/admin/products' : '/seller/products';
  if (notification.relatedType === 'IMAGE') return isAdmin ? '/admin/images' : '/seller/products';
  if (notification.relatedType === 'SETTLEMENT') return isAdmin ? '/admin/settlements' : '/seller/dashboard';
  return null;
};

export default function NotificationsPage() {
  const router = useRouter();
  const user = useAppSelector((state) => state.app.auth.user);
  const isAuthenticated = useAppSelector((state) => state.app.auth.isAuthenticated);
  const isSessionRestored = useAppSelector((state) => state.app.auth.isSessionRestored);
  const [notifications, setNotifications] = useState<InboxNotification[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  const [actionError, setActionError] = useState('');

  const loadNotifications = useCallback(async (showLoading = false) => {
    if (showLoading) setLoading(true);
    else setRefreshing(true);
    setError('');
    try {
      const response = await api.notifications.list();
      setNotifications(response.data);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not load notifications.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    if (!isSessionRestored) return;
    if (!isAuthenticated) {
      router.replace('/login');
      return;
    }
    void loadNotifications(true);
  }, [isAuthenticated, isSessionRestored, loadNotifications, router]);

  useEffect(() => {
    const refreshWhenVisible = () => {
      if (document.visibilityState === 'visible') void loadNotifications();
    };
    const interval = window.setInterval(refreshWhenVisible, 30_000);
    window.addEventListener('focus', refreshWhenVisible);
    document.addEventListener('visibilitychange', refreshWhenVisible);
    return () => {
      window.clearInterval(interval);
      window.removeEventListener('focus', refreshWhenVisible);
      document.removeEventListener('visibilitychange', refreshWhenVisible);
    };
  }, [loadNotifications]);

  const unreadCount = notifications.filter((notification) => !notification.readAt).length;

  const markAllRead = async () => {
    setActionError('');
    try {
      await api.notifications.markAllRead();
      setNotifications((current) => current.map((notification) => ({
        ...notification,
        readAt: notification.readAt || new Date().toISOString(),
      })));
    } catch (requestError) {
      setActionError(requestError instanceof Error ? requestError.message : 'Could not mark notifications as read.');
    }
  };

  const openNotification = async (notification: InboxNotification) => {
    setActionError('');
    try {
      if (!notification.readAt) {
        await api.notifications.markRead(notification.id);
        setNotifications((current) => current.map((item) =>
          item.id === notification.id ? { ...item, readAt: new Date().toISOString() } : item));
      }
      const target = getTarget(notification, user?.role);
      if (target) router.push(target);
    } catch (requestError) {
      setActionError(requestError instanceof Error ? requestError.message : 'Could not open this notification.');
    }
  };

  if (!isSessionRestored || !isAuthenticated) {
    return <div className="section" style={{ maxWidth: 920, margin: '0 auto' }}>Loading notifications...</div>;
  }

  return (
    <section className="section" style={{ maxWidth: 920, margin: '0 auto', padding: '28px 16px 64px' }}>
      <Link href="/" style={{
        display: 'inline-flex', alignItems: 'center', gap: 6, marginBottom: 18,
        color: 'var(--fk-blue, #2563eb)', fontWeight: 600,
      }}>
        <ArrowLeft size={16} /> Back to store
      </Link>
      <div style={{
        display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 16,
        flexWrap: 'wrap', marginBottom: 20,
      }}>
        <div>
          <h1 style={{ display: 'flex', alignItems: 'center', gap: 10, margin: 0, fontSize: 28 }}>
            <Bell size={25} /> Notifications
          </h1>
          <p style={{ color: '#6b7280', margin: '6px 0 0' }}>
            Order, payment, refund, and marketplace updates{unreadCount ? ` · ${unreadCount} unread` : ''}
          </p>
        </div>
        <div style={{ display: 'flex', gap: 8 }}>
          <button className="ghost-button" onClick={() => void loadNotifications()} disabled={refreshing}>
            <RefreshCw size={15} className={refreshing ? 'animate-spin' : ''} /> Refresh
          </button>
          <button className="ghost-button" onClick={() => void markAllRead()} disabled={!unreadCount}>
            <CheckCheck size={15} /> Mark all read
          </button>
        </div>
      </div>

      {(error || actionError) && (
        <div role="alert" style={{ marginBottom: 16, padding: 14, borderRadius: 8, background: '#fef2f2', color: '#b91c1c' }}>
          {error || actionError}
          {error && <button onClick={() => void loadNotifications(true)} style={{ marginLeft: 12 }}>Try again</button>}
        </div>
      )}

      {loading ? (
        <div className="admin-card">Loading notifications...</div>
      ) : notifications.length === 0 ? (
        <div className="admin-card" style={{ textAlign: 'center', padding: '52px 20px' }}>
          <Bell size={36} style={{ color: '#9ca3af', margin: '0 auto 12px' }} />
          <h2 style={{ margin: 0 }}>You’re all caught up</h2>
          <p style={{ color: '#6b7280', marginBottom: 0 }}>New order, payment, and account updates will appear here.</p>
        </div>
      ) : (
        <div style={{ display: 'grid', gap: 10 }}>
          {notifications.map((notification) => {
            const target = getTarget(notification, user?.role);
            const content = (
              <div style={{
                display: 'flex', gap: 14, padding: '18px 20px', borderRadius: 10,
                border: `1px solid ${notification.readAt ? '#e5e7eb' : '#bfdbfe'}`,
                background: notification.readAt ? '#fff' : '#eff6ff',
                boxShadow: '0 1px 3px rgba(0,0,0,.04)',
              }}>
                <span style={{
                  width: 10, height: 10, marginTop: 6, flex: '0 0 10px', borderRadius: '50%',
                  background: notification.readAt ? '#d1d5db' : 'var(--fk-blue, #2563eb)',
                }} />
                <div style={{ minWidth: 0, flex: 1 }}>
                  <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: 12 }}>
                    <strong>{notification.title}</strong>
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5, color: '#6b7280', fontSize: 12, whiteSpace: 'nowrap' }}>
                      <Clock3 size={13} /> {new Date(notification.createdAt).toLocaleString()}
                    </span>
                  </div>
                  <p style={{ margin: '6px 0 0', color: '#4b5563', lineHeight: 1.5 }}>{notification.message}</p>
                  {target && <span style={{ display: 'inline-block', marginTop: 9, color: 'var(--fk-blue, #2563eb)', fontSize: 13, fontWeight: 600 }}>View details</span>}
                </div>
              </div>
            );
            return target ? (
              <button
                key={notification.id}
                type="button"
                onClick={() => void openNotification(notification)}
                style={{ border: 0, padding: 0, width: '100%', textAlign: 'left', background: 'transparent', cursor: 'pointer' }}
              >
                {content}
              </button>
            ) : (
              <div key={notification.id}>{content}</div>
            );
          })}
        </div>
      )}
      {notifications.length === 10 && (
        <p style={{ marginTop: 14, color: '#6b7280', fontSize: 13 }}>
          Showing your latest 10 notifications. Older notifications are automatically deleted.
        </p>
      )}
    </section>
  );
}
