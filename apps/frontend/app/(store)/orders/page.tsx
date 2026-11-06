'use client';

import { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { Package, ChevronRight, ShoppingCart, RefreshCw } from 'lucide-react';
import { api } from '@/lib/api';
import type { Order } from '@/types';
import { formatPrice, formatDate, getStatusClass, formatOrderStatus } from '@/lib/format';

export default function OrdersPage() {
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [refreshing, setRefreshing] = useState(false);

  const loadOrders = useCallback(async (showLoading = false) => {
    if (showLoading) setLoading(true);
    setError('');
    try {
      const response = await api.orders.list();
      setOrders(response.data);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not load your orders.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    void loadOrders(true);
    const refreshWhenVisible = () => {
      if (document.visibilityState === 'visible') {
        setRefreshing(true);
        void loadOrders();
      }
    };
    const interval = window.setInterval(refreshWhenVisible, 15_000);
    window.addEventListener('focus', refreshWhenVisible);
    document.addEventListener('visibilitychange', refreshWhenVisible);
    return () => {
      window.clearInterval(interval);
      window.removeEventListener('focus', refreshWhenVisible);
      document.removeEventListener('visibilitychange', refreshWhenVisible);
    };
  }, [loadOrders]);

  return (
    <section className="section" style={{ maxWidth: '1400px', margin: '0 auto', padding: '16px' }}>
      <div style={{
        background: '#fff', borderRadius: '4px', boxShadow: '0 2px 4px rgba(0,0,0,.08)',
        padding: '20px 24px', marginBottom: '16px',
      }}>
        <h2 style={{ fontSize: '20px', fontWeight: 600, margin: '0 0 4px' }}>My Orders</h2>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12 }}>
          <p style={{ color: '#878787', fontSize: '14px', margin: 0 }}>Track, return, or buy again</p>
          <button className="ghost-button" onClick={() => { setRefreshing(true); void loadOrders(); }} disabled={refreshing}>
            <RefreshCw size={15} className={refreshing ? 'animate-spin' : ''} />
            {refreshing ? 'Refreshing...' : 'Refresh'}
          </button>
        </div>
      </div>

      {loading ? (
        <div style={{ background: '#fff', borderRadius: '4px', boxShadow: '0 2px 4px rgba(0,0,0,.08)' }}>
          {[1, 2, 3].map(i => (
            <div key={i} style={{ padding: '20px 24px', borderBottom: '1px solid #f0f0f0' }}>
              <div className="skeleton-line" style={{ width: '40%' }}></div>
              <div className="skeleton-line" style={{ width: '60%' }}></div>
            </div>
          ))}
        </div>
      ) : error ? (
        <div className="empty-state">
          <p role="alert">{error}</p>
          <button className="primary-button" onClick={() => { setRefreshing(true); void loadOrders(); }}>Try again</button>
        </div>
      ) : orders.length === 0 ? (
        <div className="empty-state" style={{ padding: '80px 24px' }}>
          <Package size={48} style={{ color: '#bdbdbd' }} />
          <p>No orders yet</p>
          <span style={{ color: '#878787', fontSize: '14px' }}>Looks like you haven&#39;t placed any orders</span>
          <Link href="/products" className="primary-button" style={{ marginTop: '16px' }}>
            Start Shopping <ChevronRight size={16} />
          </Link>
        </div>
      ) : (
        <div className="orders-list">
          {orders.map((order) => (
            <Link key={order.id} href={`/orders/${order.id}`} className="order-card">
              <div className="order-card-image">
                {order.items[0]?.productImage ? (
                  <img src={order.items[0].productImage} alt="" />
                ) : (
                  <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', height: '100%', color: '#bdbdbd' }}>
                    <ShoppingCart size={24} />
                  </div>
                )}
              </div>
              <div className="order-card-info">
                <span className="order-number">{order.orderNumber}</span>
                <p>{order.items.length} item{order.items.length > 1 ? 's' : ''} · {formatDate(order.createdAt)}</p>
              </div>
              <div className="order-card-status">
                <span className={`status-badge ${getStatusClass(order.status)}`}>{formatOrderStatus(order.status)}</span>
                <span className={`status-badge ${getStatusClass(order.paymentStatus)}`}>{order.paymentStatus}</span>
              </div>
              <strong className="order-card-total">{formatPrice(order.total)}</strong>
              <ChevronRight size={20} className="order-card-chevron" />
            </Link>
          ))}
        </div>
      )}
    </section>
  );
}
