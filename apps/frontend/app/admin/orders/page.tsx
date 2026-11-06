'use client';

import { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { Package, ChevronRight, MapPin, ShoppingBag, RefreshCw } from 'lucide-react';
import { api } from '@/lib/api';
import type { Order, OrderStatus } from '@/types';
import { formatPrice, formatDate, getStatusClass, formatOrderStatus } from '@/lib/format';
import { useAppFeedback } from '@/lib/app-feedback';

const statuses: OrderStatus[] = ['PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED'];
const BACKEND_STATUSES = ['PLACED', 'CONFIRMED', 'PACKING', 'READY_FOR_PICKUP', 'SHIPPED', 'DELIVERED', 'CANCELLED'];

const STATUS_COLORS: Record<string, string> = {
  PLACED:           'bg-amber-100 text-amber-700',
  PENDING:          'bg-amber-100 text-amber-700',
  CONFIRMED:        'bg-blue-100 text-blue-700',
  PROCESSING:       'bg-purple-100 text-purple-700',
  PACKING:          'bg-purple-100 text-purple-700',
  READY_FOR_PICKUP: 'bg-indigo-100 text-indigo-700',
  SHIPPED:          'bg-cyan-100 text-cyan-700',
  OUT_FOR_DELIVERY: 'bg-cyan-100 text-cyan-700',
  DELIVERED:        'bg-blue-100 text-blue-700',
  CANCELLED:        'bg-red-100 text-red-700',
};

export default function AdminOrdersPage() {
  const feedback = useAppFeedback();
  const [orders, setOrders] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [expanded, setExpanded] = useState<string | null>(null);
  const [refundInProgress, setRefundInProgress] = useState<string | null>(null);
  const [refreshing, setRefreshing] = useState(false);

  const loadOrders = useCallback(async (showLoading = false) => {
    if (showLoading) setLoading(true);
    setLoadError('');
    try {
      const res = await api.admin.getOrders();
      setOrders(res.data as any[]);
    } catch (error) {
      setLoadError(error instanceof Error ? error.message : 'Could not load orders.');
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

  const handleStatusChange = async (id: string, status: string) => {
    try {
      // Admin uses the seller endpoint but has ADMIN role which passes hasAnyRole check
      await api.seller.updateOrderStatus(id, status);
      setOrders(os => os.map(o => o.id === id ? { ...o, status } : o));
      feedback.success('Order status updated');
    } catch (err: any) {
      feedback.error('Could not update order status', err.message || 'Please try again.');
    }
  };

  const handleRefund = async (order: any) => {
    const orderId = String(order.id);
    setRefundInProgress(orderId);
    try {
      const response = await api.admin.refundOrder(orderId);
      const refund = response.data;
      setOrders(current => current.map(item => String(item.id) === orderId
        ? {
            ...item,
            paymentStatus: refund.paymentStatus === 'REFUNDED' ? 'REFUNDED' : item.paymentStatus,
            refundStatus: refund.refundStatus,
            refundAmount: refund.refundAmount,
            refundFailureReason: refund.refundFailureReason,
          }
        : item));
      if (refund.refundStatus === 'SUCCESS') {
        feedback.success('Cashfree confirmed the refund.');
      } else if (refund.refundStatus === 'FAILED') {
        feedback.error('Cashfree rejected the refund', refund.refundFailureReason || 'Check the refund details and try again.');
      } else {
        feedback.success('Refund is processing', refund.refundFailureReason || 'Check Cashfree status again before retrying.');
      }
    } catch (error) {
      feedback.error('Could not process the Cashfree refund', error instanceof Error ? error.message : 'Please try again.');
    } finally {
      setRefundInProgress(null);
    }
  };

  if (loading) return <div className="admin-content"><div className="skeleton-card" style={{ height: 300 }} /></div>;
  if (loadError) return (
    <div className="admin-content empty-state">
      <p role="alert">{loadError}</p>
      <button className="primary-button" onClick={() => void loadOrders(true)}>Try again</button>
    </div>
  );

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div><h1>Orders</h1><p>View all orders across the platform and update their status</p></div>
        <div style={{ fontSize: 13, color: '#6b7280', background: 'var(--surface-2)', padding: '8px 14px', borderRadius: 8 }}>
          <ShoppingBag size={14} style={{ display: 'inline', marginRight: 6 }} />
          {orders.length} total orders
        </div>
        <button className="secondary-button" onClick={() => { setRefreshing(true); void loadOrders(); }} disabled={refreshing}>
          <RefreshCw size={15} className={refreshing ? 'animate-spin' : ''} />
          {refreshing ? 'Refreshing...' : 'Refresh'}
        </button>
      </div>

      <div className="admin-card">
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead>
              <tr>
                <th>Order</th><th>Customer</th><th>Date</th>
                <th>Items</th><th>Total</th><th>Payment</th><th>Status</th><th>Refund</th><th>Details</th>
              </tr>
            </thead>
            <tbody>
              {orders.map((order) => (
                <>
                  <tr key={order.id} style={{ background: expanded === order.id ? 'var(--surface-2)' : 'transparent' }}>
                    <td><strong>{order.orderNumber || `#${String(order.id).padStart(6,'0')}`}</strong></td>
                    <td>{order.userName || order.customerName || '—'}</td>
                    <td style={{ fontSize: 12 }}>{formatDate(order.createdAt)}</td>
                    <td>{order.items?.length ?? 0}</td>
                    <td><strong>{formatPrice(Number(order.total || order.totalAmount))}</strong></td>
                    <td>
                      <span className={`status-badge ${STATUS_COLORS[order.paymentStatus] ?? 'bg-gray-100 text-gray-700'}`}>
                        {order.paymentStatus ?? 'PAID'}
                      </span>
                    </td>
                    <td>
                      <span className={`status-badge ${STATUS_COLORS[order.status] ?? 'bg-gray-100 text-gray-700'}`}>
                        {formatOrderStatus(order.status)}
                      </span>
                    </td>
                    <td>
                      {order.refundStatus && order.refundStatus !== 'NONE'
                        ? <span className={`status-badge ${STATUS_COLORS[order.refundStatus] ?? 'bg-gray-100 text-gray-700'}`}>{order.refundStatus}</span>
                        : '—'}
                    </td>
                    <td>
                      <button
                        className="icon-action"
                        style={{ background: '#eff6ff', color: '#3b82f6', border: '1px solid #bfdbfe', borderRadius: 6, padding: '4px 8px', cursor: 'pointer' }}
                        onClick={() => setExpanded(expanded === String(order.id) ? null : String(order.id))}
                        title="View details"
                      >
                        <ChevronRight size={15} style={{ transform: expanded === String(order.id) ? 'rotate(90deg)' : 'none', transition: '.2s' }} />
                      </button>
                    </td>
                  </tr>

                  {/* Expanded detail row */}
                  {expanded === String(order.id) && (
                    <tr key={`detail-${order.id}`}>
                      <td colSpan={9} style={{ padding: '16px 20px', background: 'var(--surface-2)', borderBottom: '2px solid var(--line)' }}>
                        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 24 }}>
                          {/* Shipping */}
                          {order.address && (
                            <div>
                              <h4 style={{ fontSize: 13, fontWeight: 600, marginBottom: 8, display: 'flex', gap: 6, alignItems: 'center' }}>
                                <MapPin size={14} /> Shipping Address
                              </h4>
                              <p style={{ fontSize: 13, color: '#4b5563', lineHeight: 1.6 }}>
                                {order.address.name}<br />
                                {order.address.addressLine1}{order.address.addressLine2 ? `, ${order.address.addressLine2}` : ''}<br />
                                {order.address.city}, {order.address.state} - {order.address.postalCode}<br />
                                {order.address.phone}
                              </p>
                            </div>
                          )}
                          {/* Items */}
                          <div>
                            <h4 style={{ fontSize: 13, fontWeight: 600, marginBottom: 8 }}>Items Ordered</h4>
                            {(order.items ?? []).map((item: any, i: number) => (
                              <div key={i} style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, padding: '4px 0', borderBottom: '1px solid var(--line)' }}>
                                <span>{item.productName} × {item.quantity}</span>
                                <strong>{formatPrice(Number(item.totalPrice || item.lineTotal))}</strong>
                              </div>
                            ))}
                            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 14, fontWeight: 600, marginTop: 8 }}>
                              <span>Total</span>
                              <span>{formatPrice(Number(order.total || order.totalAmount))}</span>
                            </div>
                            {order.status === 'CANCELLED' && order.paymentStatus === 'PAID' && order.refundStatus !== 'SUCCESS' && (
                              <div style={{ marginTop: 12 }}>
                                <button
                                  className="primary-button"
                                  disabled={refundInProgress === String(order.id)}
                                  onClick={() => void handleRefund(order)}
                                >
                                  {refundInProgress === String(order.id)
                                    ? 'Checking Cashfree...'
                                    : order.refundStatus === 'PROCESSING'
                                      ? 'Check Cashfree refund status'
                                      : 'Refund via Cashfree'}
                                </button>
                                {order.refundFailureReason && (
                                  <p role="status" style={{ fontSize: 12, color: '#92400e', marginTop: 8 }}>{order.refundFailureReason}</p>
                                )}
                              </div>
                            )}
                          </div>
                        </div>
                      </td>
                    </tr>
                  )}
                </>
              ))}
            </tbody>
          </table>
        </div>
        {orders.length === 0 && <div className="empty-state"><Package size={22} /><p>No orders yet.</p></div>}
      </div>
    </div>
  );
}
