'use client';

import { useCallback, useEffect, useState } from 'react';
import { useAppSelector } from '@/store/hooks';
import { api } from '@/lib/api';

export function NotificationBadge() {
  const isAuthenticated = useAppSelector((state) => state.app.auth.isAuthenticated);
  const isSessionRestored = useAppSelector((state) => state.app.auth.isSessionRestored);
  const [count, setCount] = useState(0);
  const [failed, setFailed] = useState(false);

  const refreshCount = useCallback(async () => {
    try {
      const response = await api.notifications.unreadCount();
      setCount(response.data);
      setFailed(false);
    } catch {
      setFailed(true);
    }
  }, []);

  useEffect(() => {
    if (!isSessionRestored || !isAuthenticated) {
      setCount(0);
      return;
    }
    void refreshCount();
    const interval = window.setInterval(() => {
      if (document.visibilityState === 'visible') void refreshCount();
    }, 30_000);
    window.addEventListener('focus', refreshCount);
    return () => {
      window.clearInterval(interval);
      window.removeEventListener('focus', refreshCount);
    };
  }, [isAuthenticated, isSessionRestored, refreshCount]);

  if (failed) {
    return <span title="Could not load unread notification count" aria-label="Notification count unavailable">!</span>;
  }
  if (!count) return null;
  return (
    <span style={{
      display: 'inline-flex',
      minWidth: 18,
      height: 18,
      padding: '0 5px',
      alignItems: 'center',
      justifyContent: 'center',
      borderRadius: 999,
      background: '#ef4444',
      color: '#fff',
      fontSize: 11,
      fontWeight: 700,
      lineHeight: 1,
    }}>
      {count > 99 ? '99+' : count}
    </span>
  );
}
