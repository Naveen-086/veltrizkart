'use client';

import { useEffect, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import Link from 'next/link';
import Script from 'next/script';
import { ArrowLeft, Package, ShoppingCart } from 'lucide-react';
import { api } from '@/lib/api';
import type { Order } from '@/types';
import { formatPrice, formatDateTime, getStatusClass, formatOrderStatus } from '@/lib/format';
import { OrderSuccessCelebration } from '@/components/order-success-celebration';

export default function OrderDetailPage() {
  const params = useParams();
  const router = useRouter();
  const [order, setOrder] = useState<Order | null>(null);
  const [loading, setLoading] = useState(true);
  const [cancelling, setCancelling] = useState(false);
  const [retryingPayment, setRetryingPayment] = useState(false);
  const [cashfreeLoaded, setCashfreeLoaded] = useState(false);
  const [cashfreeLoadError, setCashfreeLoadError] = useState(false);
  const [paymentError, setPaymentError] = useState('');
  const [paymentSuccess, setPaymentSuccess] = useState(false);

  useEffect(() => {
    let active = true;
    const loadOrder = async () => {
      try {
        const res = await api.orders.getById(params.id as string);
        if (active) setOrder(res.data);
      } catch (error) {
        if (active) setPaymentError(error instanceof Error ? error.message : 'Could not load this order.');
      } finally {
        if (active) setLoading(false);
      }
    };
    void loadOrder();
    const refreshWhenVisible = () => {
      if (document.visibilityState === 'visible') void loadOrder();
    };
    const interval = window.setInterval(refreshWhenVisible, 15_000);
    window.addEventListener('focus', refreshWhenVisible);
    document.addEventListener('visibilitychange', refreshWhenVisible);

    const query = new URLSearchParams(window.location.search);
    const cashfreeOrderId = query.get('cashfree_order_id');
    const marketplaceOrderId = query.get('marketplace_order_id');
    if (cashfreeOrderId && marketplaceOrderId === params.id) {
      setRetryingPayment(true);
      api.payments.verify(marketplaceOrderId, cashfreeOrderId).then(async (response) => {
        if (response.data.status !== 'SUCCESS') throw new Error('Cashfree has not confirmed this payment yet.');
        const updatedOrder = await api.orders.getById(params.id as string);
        if (active) {
          setOrder(updatedOrder.data);
          window.history.replaceState({}, '', `/orders/${params.id}`);
          setPaymentSuccess(true);
        }
      }).catch((error: unknown) => {
        if (active) setPaymentError(error instanceof Error ? error.message : 'Could not verify the payment.');
      }).finally(() => {
        if (active) setRetryingPayment(false);
      });
    }
    return () => {
      active = false;
      window.clearInterval(interval);
      window.removeEventListener('focus', refreshWhenVisible);
      document.removeEventListener('visibilitychange', refreshWhenVisible);
    };
  }, [params.id]);

  const handleRetryPayment = async () => {
    setPaymentError('');
    setRetryingPayment(true);
    try {
      const response = await api.payments.retryOrder(params.id as string);
      const payment = response.data;
      if (payment.provider !== 'CASHFREE' || !payment.paymentSessionId) {
        throw new Error('Cashfree did not return a payment session. Please try again.');
      }
      if (!(window as any).Cashfree) throw new Error('Cashfree Checkout is not available. Refresh and try again.');
      const cashfree = (window as any).Cashfree({ mode: payment.cashfreeMode });
      const checkoutResult = await cashfree.checkout({
        paymentSessionId: payment.paymentSessionId,
        redirectTarget: '_self',
      });
      if (checkoutResult?.error) {
        throw new Error(checkoutResult.error.message || 'Cashfree Checkout could not be opened.');
      }
    } catch (error) {
      setPaymentError(error instanceof Error ? error.message : 'Could not restart payment.');
      setRetryingPayment(false);
    }
  };

  const handleCancel = async () => {
    setCancelling(true);
    setPaymentError('');
    try {
      await api.orders.cancel(params.id as string);
      const updatedOrder = await api.orders.getById(params.id as string);
      setOrder(updatedOrder.data);
    } catch (error) {
      setPaymentError(error instanceof Error ? error.message : 'Could not cancel this order.');
    } finally {
      setCancelling(false);
    }
  };

  if (loading) return (
    <div className="section" style={{ padding: '16px' }}>
      <div style={{ background: '#fff', borderRadius: '4px', boxShadow: '0 2px 4px rgba(0,0,0,.08)', padding: '24px' }}>
        <div className="skeleton-line" style={{ width: '30%', height: '20px' }}></div>
        <div className="skeleton-line" style={{ width: '50%' }}></div>
        <div className="skeleton-line" style={{ width: '80%', height: '80px', marginTop: '20px' }}></div>
      </div>
    </div>
  );

  if (paymentSuccess) {
    return <OrderSuccessCelebration orderNumber={order?.orderNumber} />;
  }

  if (!order) return (
    <div className="section">
      <div className="empty-state">
        <Package size={40} />
        <p>Order not found</p>
        <Link href="/orders" className="primary-button">Back to Orders</Link>
      </div>
    </div>
  );

  const canCancel = order.status === 'PENDING' || order.status === 'CONFIRMED';
  const canRetryPayment = order.status === 'PENDING' && order.paymentStatus === 'PENDING';

  return (
    <>
    <Script
      src="https://sdk.cashfree.com/js/v3/cashfree.js"
      strategy="afterInteractive"
      onReady={() => setCashfreeLoaded(true)}
      onError={() => setCashfreeLoadError(true)}
    />
    <section className="section" style={{ maxWidth: '1400px', margin: '0 auto', padding: '16px' }}>
      <Link href="/orders" className="back-link"><ArrowLeft size={16} /> Back to orders</Link>

      <div className="order-detail">
        <div className="order-detail-header">
          <div>
            <p className="eyebrow" style={{ color: 'var(--fk-blue)' }}>Order {order.orderNumber}</p>
            <h2>Order Details</h2>
            <span className="order-date">{formatDateTime(order.createdAt)}</span>
          </div>
          <div className="order-detail-status">
            <span className={`status-badge ${getStatusClass(order.status)}`}>{formatOrderStatus(order.status)}</span>
            <span className={`status-badge ${getStatusClass(order.paymentStatus)}`}>{order.paymentStatus}</span>
          </div>
        </div>

        {order.status === 'CANCELLED' && order.paymentStatus === 'PAID' && (
          <div role="status" style={{ marginTop: 16, padding: '12px 16px', color: '#854d0e', background: '#fefce8', borderRadius: 6 }}>
            Your cancellation is recorded. The admin will review and process your Cashfree refund
            {order.refundStatus && order.refundStatus !== 'NONE' ? ` (${order.refundStatus.toLowerCase()})` : ''}.
          </div>
        )}

        {(order.status === 'SHIPPED' || order.status === 'OUT_FOR_DELIVERY' || order.status === 'DELIVERED') && (
          <div role="status" style={{ marginTop: 16, padding: '12px 16px', color: '#155e75', background: '#ecfeff', borderRadius: 6 }}>
            <strong>{formatOrderStatus(order.status)}</strong>
            <p style={{ margin: '4px 0 0' }}>
              {order.status === 'SHIPPED'
                ? 'Your courier picked up the order from the seller.'
                : order.status === 'OUT_FOR_DELIVERY'
                  ? 'Your courier marked the order out for delivery to your address.'
                  : 'Your courier confirmed that the order was delivered to your address.'}
            </p>
          </div>
        )}

        <div className="order-detail-items">
          {order.items.map((item) => (
            <div key={item.id} className="order-item-row">
              <div className="order-item-image">
                {item.productImage ? (
                  <img src={item.productImage} alt={item.productName} />
                ) : (
                  <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', height: '100%', color: '#bdbdbd' }}>
                    <ShoppingCart size={20} />
                  </div>
                )}
              </div>
              <div className="order-item-info"><h4>{item.productName}</h4><p>SKU: {item.sku}</p><span>Qty {item.quantity}</span></div>
              <strong>{formatPrice(item.totalPrice)}</strong>
            </div>
          ))}
        </div>

        <div className="order-detail-summary">
          <div className="summary-row"><span>Subtotal</span><strong>{formatPrice(order.subtotal)}</strong></div>
          <div className="summary-row"><span>Shipping</span><strong style={{ color: order.shipping === 0 ? 'var(--fk-blue)' : undefined }}>{order.shipping === 0 ? 'FREE' : formatPrice(order.shipping)}</strong></div>
          <div className="summary-divider" />
          <div className="summary-row total"><span>Total</span><strong>{formatPrice(order.total)}</strong></div>
        </div>

        {order.address && (
          <div className="order-detail-address">
            <p className="eyebrow" style={{ color: 'var(--fk-blue)' }}>Delivery Address</p>
            <strong>{order.address.name}</strong>
            <p>{order.address.addressLine1}{order.address.addressLine2 ? `, ${order.address.addressLine2}` : ''}</p>
            <p>{order.address.city}, {order.address.state} {order.address.postalCode}</p>
            <p>{order.address.phone}</p>
          </div>
        )}

        {paymentError && (
          <div role="alert" style={{ marginTop: 16, padding: '12px 16px', color: '#b91c1c', background: '#fef2f2', borderRadius: 6 }}>
            {paymentError}
          </div>
        )}

        {canRetryPayment && (
          <button
            className="primary-button"
            onClick={handleRetryPayment}
            disabled={retryingPayment || !cashfreeLoaded || cashfreeLoadError}
            style={{ marginTop: 16, marginRight: 12 }}
          >
            {retryingPayment ? 'Connecting to Cashfree...' : cashfreeLoadError ? 'Payment unavailable' : !cashfreeLoaded ? 'Loading payment...' : 'Pay Now'}
          </button>
        )}

        {canCancel && (
          <button className="cancel-button" onClick={handleCancel} disabled={cancelling}>
            {cancelling ? 'Cancelling...' : 'Cancel Order'}
          </button>
        )}
      </div>
    </section>
    </>
  );
}
