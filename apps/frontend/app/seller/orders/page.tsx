'use client';

import { useEffect, useState } from 'react';
import { Package, ChevronDown, User, Mail, Phone, MapPin, Bell } from 'lucide-react';
import { api } from '@/lib/api';
import { formatPrice, formatDate, formatDateTime, formatOrderStatus } from '@/lib/format';
import { useAppFeedback } from '@/lib/app-feedback';

const SELLER_STATUSES = ['CONFIRMED', 'PACKING', 'READY_FOR_PICKUP'];

const STATUS_COLORS: Record<string, string> = {
  PLACED:           'bg-amber-100 text-amber-700',
  CONFIRMED:        'bg-blue-100 text-blue-700',
  PACKING:          'bg-purple-100 text-purple-700',
  READY_FOR_PICKUP: 'bg-indigo-100 text-indigo-700',
  SHIPPED:          'bg-indigo-100 text-indigo-700',
  OUT_FOR_DELIVERY: 'bg-cyan-100 text-cyan-700',
  DELIVERED:        'bg-blue-100 text-blue-700',
  CANCELLED:        'bg-red-100 text-red-700',
};

export default function SellerOrdersPage() {
  const feedback = useAppFeedback();
  const [orders, setOrders] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [updating, setUpdating] = useState<number | null>(null);
  const [expanded, setExpanded] = useState<number | null>(null);
  const [courierPayoutDrafts, setCourierPayoutDrafts] = useState<Record<number, string>>({});
  const [savingCourierPayout, setSavingCourierPayout] = useState<number | null>(null);
  const [retryingCourier, setRetryingCourier] = useState<number | null>(null);
  const [notifications, setNotifications] = useState<any[]>([]);
  const [loadError, setLoadError] = useState('');
  const [notificationError, setNotificationError] = useState('');
  const [settlements, setSettlements] = useState<any[]>([]);
  const [settlementError, setSettlementError] = useState('');
  const sortedOrders = [...orders].sort((first, second) => {
    const firstTime = Date.parse(first.createdAt ?? '');
    const secondTime = Date.parse(second.createdAt ?? '');
    if (Number.isFinite(firstTime) && Number.isFinite(secondTime) && firstTime !== secondTime) {
      return secondTime - firstTime;
    }
    return Number(second.id) - Number(first.id);
  });

  useEffect(() => {
    let active = true;
    const refreshOrders = async () => {
      try {
        const response = await api.seller.getOrders();
        if (active) {
          setOrders(response.data);
          setLoadError('');
        }
      } catch (error) {
        if (active) {
          setLoadError(error instanceof Error ? error.message : 'Could not refresh seller orders.');
        }
      }
    };
    const refreshSettlements = async () => {
      try {
        const response = await api.seller.getSettlements();
        if (active) {
          setSettlements(response.data);
          setSettlementError('');
        }
      } catch (error) {
        if (active) {
          setSettlementError(error instanceof Error ? error.message : 'Could not load seller payout status.');
        }
      }
    };
    Promise.all([api.seller.getOrders(), api.seller.getNotifications()])
      .then(([ordersResponse, notificationsResponse]) => {
        if (!active) return;
        setOrders(ordersResponse.data);
        setNotifications(notificationsResponse.data);
      }).catch(async (error: unknown) => {
        if (!active) return;
        setNotificationError(error instanceof Error ? error.message : 'Could not load seller notifications.');
        try {
          const response = await api.seller.getOrders();
          if (active) setOrders(response.data);
        } catch (orderError) {
          if (active) setLoadError(orderError instanceof Error ? orderError.message : 'Could not load seller orders.');
        }
      })
      .finally(() => { if (active) setLoading(false); });
    void refreshSettlements();
    const orderInterval = window.setInterval(() => void refreshOrders(), 15_000);
    const settlementInterval = window.setInterval(() => void refreshSettlements(), 15000);
    return () => {
      active = false;
      window.clearInterval(orderInterval);
      window.clearInterval(settlementInterval);
    };
  }, []);

  const markNotificationRead = async (id: number) => {
    try {
      await api.seller.markNotificationRead(id);
      setNotifications(current => current.map(item => item.id === id ? { ...item, read: true } : item));
    } catch (error) {
      feedback.error('Could not update notification', error instanceof Error ? error.message : 'Please try again.');
    }
  };

  const handleStatusUpdate = async (orderId: number, status: string) => {
    setUpdating(orderId);
    try {
      await api.seller.updateOrderStatus(String(orderId), status);
      setOrders(prev => prev.map(o => o.id === orderId ? { ...o, status } : o));
      if (status === 'READY_FOR_PICKUP') {
        try {
          const response = await api.seller.getOrders();
          setOrders(response.data);
        } catch (refreshError) {
          feedback.error(
            'Order updated; courier details could not refresh',
            refreshError instanceof Error ? refreshError.message : 'Refresh the orders page to see the latest assignment.',
          );
          return;
        }
      }
      feedback.success('Order status updated');
    } catch (err: any) {
      feedback.error('Could not update order status', err.message || 'Please try again.');
    } finally { setUpdating(null); }
  };

  const handleCourierPayoutSave = async (orderId: number, value: string) => {
    const amount = Number(value);
    if (!Number.isFinite(amount) || amount < 0) {
      feedback.error('Invalid delivery fee', 'Enter a valid non-negative amount.');
      return;
    }
    setSavingCourierPayout(orderId);
    try {
      const response = await api.seller.setCourierPayout(String(orderId), amount);
      setOrders(prev => prev.map(order => order.id === orderId
        ? { ...order, courierPayoutAmount: Number(response.data) }
        : order));
      setCourierPayoutDrafts(prev => {
        const next = { ...prev };
        delete next[orderId];
        return next;
      });
      feedback.success('Delivery fee saved');
    } catch (error) {
      feedback.error('Could not save delivery fee', error instanceof Error ? error.message : 'Please try again.');
    } finally {
      setSavingCourierPayout(null);
    }
  };

  const handleCourierAssignmentRetry = async (orderId: number) => {
    setRetryingCourier(orderId);
    try {
      await api.seller.retryCourierAssignment(String(orderId));
      const response = await api.seller.getOrders();
      setOrders(response.data);
      feedback.success('Courier assigned', 'Courier pickup and customer details are now available.');
    } catch (error) {
      try {
        const response = await api.seller.getOrders();
        setOrders(response.data);
      } catch (refreshError) {
        feedback.error(
          'Could not refresh courier assignment',
          `${error instanceof Error ? error.message : 'Courier assignment failed.'} ${refreshError instanceof Error ? refreshError.message : 'Reload the orders page to see current details.'}`,
        );
        return;
      }
      feedback.error(
        'Could not assign courier',
        error instanceof Error
          ? error.message
          : 'Check for an approved courier in the seller city and state, then try again.',
      );
    } finally {
      setRetryingCourier(null);
    }
  };

  if (loading) return <div className="admin-content"><div className="skeleton-card" style={{ height: 400 }} /></div>;

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div><h1>Orders</h1><p>Orders containing your products — update status as you fulfill them</p></div>
      </div>
      {loadError && <div className="auth-error" role="alert">{loadError} <button onClick={() => window.location.reload()}>Try again</button></div>}
      {notificationError && <div className="auth-error" role="alert">Could not load seller notifications: {notificationError}</div>}
      {settlementError && <div className="auth-error" role="alert">Could not load seller payout status: {settlementError}</div>}

      {notifications.length > 0 && (
        <section aria-label="Seller notifications" style={{ marginBottom: 20 }}>
          <h2 style={{ fontSize: 17, marginBottom: 10, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Bell size={18} /> Notifications
          </h2>
          <div style={{ display: 'grid', gap: 8 }}>
            {notifications.map(notification => (
              <article key={notification.id} style={{ padding: 14, borderRadius: 8, border: '1px solid var(--line)', background: notification.read ? 'var(--surface)' : '#fffbeb' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12 }}>
                  <div>
                    <strong>{notification.title}</strong>
                    <p style={{ fontSize: 13, margin: '4px 0' }}>{notification.message}</p>
                    <small style={{ color: '#6b7280' }}>
                      Email: {notification.emailStatus === 'SENT' ? 'sent' : notification.emailStatus === 'NOT_CONFIGURED' ? 'not configured' : notification.emailStatus.toLowerCase()}
                      {notification.emailError ? ` — ${notification.emailError}` : ''}
                    </small>
                  </div>
                  {!notification.read && (
                    <button onClick={() => void markNotificationRead(notification.id)} className="secondary-button">
                      Mark read
                    </button>
                  )}
                </div>
              </article>
            ))}
          </div>
        </section>
      )}

      {orders.length === 0 ? (
        <div className="empty-state"><Package size={28} /><p>No orders yet.</p></div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {sortedOrders.map((order) => (
            <div key={order.id} className="admin-card" style={{ padding: 0, overflow: 'hidden' }}>
              {/* Order header row */}
              <div
                style={{ display: 'grid', gridTemplateColumns: '1fr auto auto auto auto', gap: 16, alignItems: 'center', padding: '16px 20px', cursor: 'pointer', background: expanded === order.id ? 'var(--surface-2)' : 'transparent' }}
                onClick={() => setExpanded(expanded === order.id ? null : order.id)}
              >
                <div>
                  <strong style={{ fontSize: 15 }}>Order #{String(order.id).padStart(6, '0')}</strong>
                  <p style={{ fontSize: 12, color: '#6b7280', margin: '2px 0 0' }}>
                    {order.createdAt ? formatDate(order.createdAt) : '—'}
                    {' · '}{order.items?.length ?? 0} item{(order.items?.length ?? 0) !== 1 ? 's' : ''}
                  </p>
                </div>
                <div style={{ textAlign: 'right' }}>
                  <span style={{ fontSize: 13, color: '#6b7280' }}>Customer</span>
                  <p style={{ fontSize: 14, fontWeight: 600, margin: '2px 0 0' }}>{order.customerName || '—'}</p>
                </div>
                <div style={{ textAlign: 'right' }}>
                  <span style={{ fontSize: 13, color: '#6b7280' }}>Total</span>
                  <p style={{ fontSize: 14, fontWeight: 600, margin: '2px 0 0' }}>{formatPrice(Number(order.totalAmount))}</p>
                </div>
                <span className={`status-badge ${STATUS_COLORS[order.status] ?? 'bg-gray-100 text-gray-700'}`}>
                  {formatOrderStatus(order.status)}
                </span>
                <span className={`status-badge ${order.paymentStatus === 'SUCCESS' ? 'bg-green-100 text-green-700' : 'bg-amber-100 text-amber-700'}`}>
                  Payment {order.paymentStatus === 'SUCCESS' ? 'paid' : 'pending'}
                </span>
                <ChevronDown size={18} style={{ color: '#9ca3af', transform: expanded === order.id ? 'rotate(180deg)' : 'none', transition: '.2s' }} />
              </div>

              {/* Expanded detail */}
              {expanded === order.id && (
                <div style={{ padding: '0 20px 20px', borderTop: '1px solid var(--line)' }}>
                  <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 24, marginTop: 20 }}>
                    {/* Customer info */}
                    <div>
                      <h4 style={{ fontSize: 13, fontWeight: 600, color: '#374151', marginBottom: 12 }}>Customer Details</h4>
                      <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                        {order.customerName && (
                          <div style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13 }}>
                            <User size={14} style={{ color: '#6b7280', flexShrink: 0 }} />
                            <span>{order.customerName}</span>
                          </div>
                        )}
                        {order.customerEmail && (
                          <div style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13 }}>
                            <Mail size={14} style={{ color: '#6b7280', flexShrink: 0 }} />
                            <a href={`mailto:${order.customerEmail}`} style={{ color: '#3b82f6' }}>{order.customerEmail}</a>
                          </div>
                        )}
                        {order.customerPhone && (
                          <div style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13 }}>
                            <Phone size={14} style={{ color: '#6b7280', flexShrink: 0 }} />
                            <span>{order.customerPhone}</span>
                          </div>
                        )}
                        {order.shippingAddress && (
                          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start', fontSize: 13 }}>
                            <MapPin size={14} style={{ color: '#6b7280', flexShrink: 0, marginTop: 2 }} />
                            <span style={{ lineHeight: 1.5, color: '#4b5563' }}>{order.shippingAddress}</span>
                          </div>
                        )}
                      </div>
                    </div>

                    {/* Update status */}
                    <div>
                      {['READY_FOR_PICKUP', 'SHIPPED', 'DELIVERED'].includes(order.status) && (
                        <section className="admin-card" style={{ padding: 14, marginBottom: 16 }}>
                          <h4 style={{ fontSize: 13, fontWeight: 600, margin: '0 0 8px' }}>Courier assignment</h4>
                          {order.courierDetails ? (
                            <>
                              <p style={{ fontSize: 13, margin: '4px 0' }}>
                                <strong>{order.courierDetails.businessName}</strong>
                                {order.courierDetails.contactName ? ` — ${order.courierDetails.contactName}` : ''}
                              </p>
                              <p style={{ fontSize: 13, margin: '4px 0' }}>
                                Phone: <a href={`tel:${order.courierDetails.phone}`}>{order.courierDetails.phone}</a>
                              </p>
                              <p style={{ fontSize: 13, margin: '4px 0' }}>
                                Email: <a href={`mailto:${order.courierDetails.email}`}>{order.courierDetails.email}</a>
                              </p>
                              <p style={{ fontSize: 13, margin: '4px 0' }}>
                                Service area: {order.courierDetails.serviceAddress}
                              </p>
                              {order.courierDetails.pickedUpAt && (
                                <p style={{ fontSize: 13, margin: '4px 0' }}>
                                  Picked up from seller: {formatDateTime(order.courierDetails.pickedUpAt)}
                                </p>
                              )}
                              {order.courierDetails.outForDeliveryAt && (
                                <p style={{ fontSize: 13, margin: '4px 0' }}>
                                  Status: Out for delivery · {formatDateTime(order.courierDetails.outForDeliveryAt)}
                                </p>
                              )}
                              {order.courierDetails.deliveredAt && (
                                <p style={{ fontSize: 13, margin: '4px 0' }}>
                                  Delivered to customer: {formatDateTime(order.courierDetails.deliveredAt)}
                                </p>
                              )}
                              {order.status === 'READY_FOR_PICKUP' && !order.courierDetails.pickedUpAt && (
                                <button
                                  className="secondary-button"
                                  disabled={retryingCourier === Number(order.id)}
                                  onClick={() => void handleCourierAssignmentRetry(Number(order.id))}
                                >
                                  {retryingCourier === Number(order.id) ? 'Checking local couriers...' : 'Recheck local courier'}
                                </button>
                              )}
                            </>
                          ) : (
                            <div>
                              <p style={{ fontSize: 13, color: '#b45309', margin: '0 0 8px' }}>
                                No courier serving this seller&apos;s city and state is assigned. An approved, available local courier is required.
                              </p>
                              <button
                                className="secondary-button"
                                disabled={retryingCourier === Number(order.id)}
                                onClick={() => void handleCourierAssignmentRetry(order.id)}
                              >
                                {retryingCourier === Number(order.id) ? 'Checking local couriers...' : 'Retry courier assignment'}
                              </button>
                            </div>
                          )}
                        </section>
                      )}
                      {order.status === 'READY_FOR_PICKUP' && (() => {
                        const settlement = settlements.find(item => Number(item.orderId) === Number(order.id));
                        const payoutStatus = settlement?.payoutStatus ?? 'NOT_STARTED';
                        const directPaymentStatus = settlement?.courierPayoutStatus;
                        const deliveryFee = Number(order.courierPayoutAmount ?? 0);

                        return (
                          <section className="admin-card" style={{ padding: 14, marginBottom: 16 }}>
                            <h4 style={{ fontSize: 13, fontWeight: 600, margin: '0 0 8px' }}>
                              Seller payout, then courier payment
                            </h4>
                            <p style={{ fontSize: 13, margin: 0 }}>
                              Admin payout: <strong>{payoutStatus.replaceAll('_', ' ')}</strong>
                            </p>
                            {payoutStatus === 'SUCCESS' && deliveryFee > 0 ? (
                              <p style={{ fontSize: 13, margin: '8px 0 0' }}>
                                {directPaymentStatus === 'PAID_DIRECTLY_BY_SELLER'
                                  ? `Direct courier payment of ${formatPrice(deliveryFee)} was confirmed by the courier.`
                                  : `Pay ${formatPrice(deliveryFee)} directly to the courier at pickup. The courier must confirm receipt before confirming pickup.`}
                              </p>
                            ) : payoutStatus === 'SUCCESS' ? (
                              <p style={{ fontSize: 13, margin: '8px 0 0' }}>
                                No direct courier fee is due. The courier can confirm pickup.
                              </p>
                            ) : (
                              <p style={{ fontSize: 13, color: '#6b7280', margin: '8px 0 0' }}>
                                Pay the courier only after the admin payout to you succeeds. Pickup stays unavailable until then.
                              </p>
                            )}
                          </section>
                        );
                      })()}
                      <h4 style={{ fontSize: 13, fontWeight: 600, color: '#374151', marginBottom: 8 }}>
                        Direct courier delivery fee
                      </h4>
                      <p style={{ fontSize: 12, color: '#6b7280', marginTop: 0 }}>
                        Set the delivery fee you will pay directly to the assigned courier at pickup. The admin payout to you is separate.
                      </p>
                      <div style={{ display: 'flex', gap: 8, marginBottom: 20 }}>
                        <input
                          aria-label={`Courier payout for order ${order.id}`}
                          type="number"
                          min="0"
                          step="0.01"
                          value={courierPayoutDrafts[order.id]
                            ?? (order.courierPayoutAmount == null ? '' : String(order.courierPayoutAmount))}
                          onChange={event => setCourierPayoutDrafts(prev => ({
                            ...prev,
                            [order.id]: event.target.value,
                          }))}
                          disabled={['READY_FOR_PICKUP', 'SHIPPED', 'DELIVERED'].includes(order.status)}
                        />
                        <button
                          className="secondary-button"
                          disabled={savingCourierPayout === order.id
                            || !Object.prototype.hasOwnProperty.call(courierPayoutDrafts, order.id)}
                          onClick={() => void handleCourierPayoutSave(
                            order.id,
                            courierPayoutDrafts[order.id] ?? String(order.courierPayoutAmount ?? ''),
                          )}
                        >
                          {savingCourierPayout === order.id ? 'Saving...' : 'Save payout'}
                        </button>
                      </div>
                      <h4 style={{ fontSize: 13, fontWeight: 600, color: '#374151', marginBottom: 12 }}>Update Order Status</h4>
                      {order.paymentStatus !== 'SUCCESS' ? (
                        <p style={{ fontSize: 13, color: '#6b7280' }}>Fulfillment actions become available after payment is confirmed.</p>
                      ) : order.status === 'CANCELLED' || order.status === 'DELIVERED' ? (
                        <p style={{ fontSize: 13, color: '#6b7280' }}>This order is {formatOrderStatus(order.status).toLowerCase()} and cannot be updated.</p>
                      ) : order.status === 'SHIPPED' ? (
                        <p style={{ fontSize: 13, color: '#6b7280' }}>The courier has picked up this order. The courier partner will mark it out for delivery and then confirm delivery.</p>
                      ) : order.status === 'OUT_FOR_DELIVERY' ? (
                        <p style={{ fontSize: 13, color: '#6b7280' }}>The courier marked this order out for delivery. The courier partner will confirm once it reaches the customer.</p>
                      ) : order.status === 'READY_FOR_PICKUP' ? (
                        <p style={{ fontSize: 13, color: '#6b7280' }}>This order is ready for the assigned courier to pick up.</p>
                      ) : (
                        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                          {SELLER_STATUSES.filter(s => {
                            const ORDER = ['PLACED','CONFIRMED','PACKING','READY_FOR_PICKUP'];
                            return ORDER.indexOf(s) > ORDER.indexOf(order.status);
                          }).map(s => (
                            <button
                              key={s}
                              disabled={updating === order.id}
                              onClick={() => handleStatusUpdate(order.id, s)}
                              style={{ padding: '8px 14px', borderRadius: 6, border: '1px solid #e5e7eb', background: '#f9fafb', fontSize: 13, cursor: 'pointer', textAlign: 'left', fontWeight: 500 }}
                            >
                              {updating === order.id ? 'Updating...' : `Mark as ${s.replace(/_/g, ' ')}`}
                            </button>
                          ))}
                        </div>
                      )}
                    </div>
                  </div>

                  {/* Items */}
                  <div style={{ marginTop: 20 }}>
                    <h4 style={{ fontSize: 13, fontWeight: 600, color: '#374151', marginBottom: 10 }}>Your Items in This Order</h4>
                    <table className="admin-table" style={{ fontSize: 13 }}>
                      <thead><tr><th>Product</th><th>Qty</th><th>Unit Price</th><th>Total</th></tr></thead>
                      <tbody>
                        {(order.items ?? []).map((item: any, i: number) => (
                          <tr key={i}>
                            <td><strong>{item.productName}</strong></td>
                            <td>{item.quantity}</td>
                            <td>{formatPrice(Number(item.unitPrice))}</td>
                            <td>{formatPrice(Number(item.lineTotal))}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>

                  <div style={{ marginTop: 16, display: 'flex', gap: 24, fontSize: 13, justifyContent: 'flex-end' }}>
                    <span>Commission ({order.commissionRate}%): <strong style={{ color: '#dc2626' }}>-{formatPrice(Number(order.commissionAmount))}</strong></span>
                    <span>Your payout: <strong style={{ color: 'var(--fk-blue)', fontSize: 15 }}>{formatPrice(Number(order.sellerPayout))}</strong></span>
                  </div>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
