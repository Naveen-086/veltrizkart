'use client';

import { useEffect, useState } from 'react';
import Script from 'next/script';
import { Check, ArrowRight, MapPin, CreditCard, Shield, Truck } from 'lucide-react';
import { api } from '@/lib/api';
import { useAppSelector, useAppDispatch } from '@/store/hooks';
import { clearCart } from '@/store/appSlice';
import type { Address } from '@/types';
import { formatPrice } from '@/lib/format';
import { OrderSuccessCelebration } from '@/components/order-success-celebration';

export default function CheckoutPage() {
  const cart = useAppSelector((s) => s.app.cart);
  const dispatch = useAppDispatch();
  const [addresses, setAddresses] = useState<Address[]>([]);
  const [selectedAddress, setSelectedAddress] = useState<string>('');
  const [loading, setLoading] = useState(true);
  const [placing, setPlacing] = useState(false);
  const [success, setSuccess] = useState(false);
  const [error, setError] = useState('');
  const [step, setStep] = useState(1);
  const [cashfreeLoaded, setCashfreeLoaded] = useState(false);
  const [cashfreeLoadError, setCashfreeLoadError] = useState(false);

  useEffect(() => {
    api.customer.getAddresses().then((res) => {
      setAddresses(res.data ?? []);
      const def = (res.data ?? []).find((a) => a.isDefault);
      setSelectedAddress(String(def?.id ?? res.data?.[0]?.id ?? ''));
      setLoading(false);
    }).catch((addressError: unknown) => {
      setError(addressError instanceof Error ? addressError.message : 'Could not load your delivery addresses.');
      setLoading(false);
    });

    const params = new URLSearchParams(window.location.search);
    const cashfreeOrderId = params.get('cashfree_order_id');
    const marketplaceOrderId = params.get('marketplace_order_id');
    if (cashfreeOrderId && marketplaceOrderId) {
      setPlacing(true);
      api.payments.verify(marketplaceOrderId, cashfreeOrderId).then((res) => {
        if (res.data.status !== 'SUCCESS') {
          throw new Error('Cashfree has not confirmed this payment yet.');
        }
        dispatch(clearCart());
        window.history.replaceState({}, '', '/checkout');
        setSuccess(true);
      }).catch((paymentError: unknown) => {
        setError(paymentError instanceof Error ? paymentError.message : 'Could not verify the Cashfree payment.');
      }).finally(() => setPlacing(false));
    }
  }, [dispatch]);

  const shipping = cart.totalAmount >= 1999 ? 0 : 99;
  const total = cart.totalAmount + shipping;

  const handleCheckout = async () => {
    if (!selectedAddress) {
      setError('Please select a delivery address.');
      return;
    }
    setError('');
    setPlacing(true);
    try {
      // Sync Redux cart → backend cart before placing order
      await api.cart.clear();
      for (const item of cart.items) {
        await api.cart.addItem({ productId: Number(item.productId), quantity: item.quantity });
      }

      // Place the order — backend reads cart from DB, computes total
      const orderRes = await api.orders.create({
        shippingAddressId: Number(selectedAddress),
      } as any);
      const orderId = orderRes.data.id;

      // Create a Cashfree order; payment is confirmed after the gateway redirects back.
      const paymentRes = await api.payments.createOrder(orderId);
      const cashfreeData = paymentRes.data;
      if (cashfreeData.provider !== 'CASHFREE' || !cashfreeData.providerOrderId || !cashfreeData.paymentSessionId) {
        throw new Error('Cashfree did not return a complete payment session. Check the Cashfree configuration and try again.');
      }
      if (typeof window === 'undefined' || !(window as any).Cashfree) {
        throw new Error('Cashfree Checkout could not be loaded. Check your connection and try again.');
      }
      const cashfree = (window as any).Cashfree({ mode: cashfreeData.cashfreeMode });
      const result = await cashfree.checkout({
        paymentSessionId: cashfreeData.paymentSessionId,
        redirectTarget: '_self',
      });
      if (result?.error) {
        throw new Error(result.error.message || 'Cashfree Checkout could not be opened.');
      }
    } catch (err: any) {
      setError(err?.message ?? 'Failed to place order. Please try again.');
    } finally {
      setPlacing(false);
    }
  };

  if (success) return <OrderSuccessCelebration />;

  if (!cart.isRestored) return (
    <div className="section">
      <div className="empty-state" aria-live="polite">Loading your cart…</div>
    </div>
  );

  if (cart.items.length === 0) return (
    <div className="section">
      <div className="empty-state">
        <p>Your cart is empty</p>
        <a href="/products" className="primary-button" style={{ marginTop: '8px' }}>Continue Shopping <ArrowRight size={14} /></a>
      </div>
    </div>
  );

  return (
    <>
      <Script
        src="https://sdk.cashfree.com/js/v3/cashfree.js"
        strategy="afterInteractive"
        onReady={() => setCashfreeLoaded(true)}
        onError={() => setCashfreeLoadError(true)}
      />
      <section className="section" style={{ maxWidth: '1400px', margin: '0 auto', padding: '16px' }}>
        {/* Checkout Steps */}
        <div style={{
          display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '0',
          background: '#fff', borderRadius: '4px', boxShadow: '0 2px 4px rgba(0,0,0,.08)',
          padding: '16px 24px', marginBottom: '16px',
        }}>
          {[
            { num: 1, label: 'Login', done: true },
            { num: 2, label: 'Delivery Address', done: step >= 1 },
            { num: 3, label: 'Order Summary', done: step >= 2 },
            { num: 4, label: 'Payment', done: false },
          ].map((s, i) => (
            <div key={s.num} style={{ display: 'flex', alignItems: 'center' }}>
              <div style={{
                display: 'flex', alignItems: 'center', gap: '8px',
              }}>
                <div style={{
                  width: '24px', height: '24px', borderRadius: '50%',
                  background: s.done ? 'var(--fk-blue)' : '#dedfd8',
                  color: s.done ? '#fff' : '#878787',
                  display: 'flex', alignItems: 'center', justifyContent: 'center',
                  fontSize: '12px', fontWeight: 700,
                }}>
                  {s.done ? <Check size={14} /> : s.num}
                </div>
                <span style={{ fontSize: '13px', fontWeight: s.done ? 600 : 400, color: s.done ? 'var(--fk-blue)' : '#737b74' }}>{s.label}</span>
              </div>
              {i < 3 && <div style={{ width: '40px', height: '2px', background: '#e0e0e0', margin: '0 8px' }} />}
            </div>
          ))}
        </div>

        <div className="checkout-layout">
          <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
            {/* Address block */}
            <div style={{ background: '#fff', borderRadius: '4px', boxShadow: '0 2px 4px rgba(0,0,0,.08)', overflow: 'hidden' }}>
              <div style={{
                background: 'var(--fk-blue)', color: '#fff', padding: '12px 20px',
                display: 'flex', alignItems: 'center', gap: '10px',
                fontSize: '15px', fontWeight: 600,
              }}>
                <MapPin size={18} /> Delivery Address
              </div>
              <div style={{ padding: '20px' }}>
                {loading ? <div className="skeleton-line" /> : addresses.length === 0 ? (
                  <p style={{ color: '#737b74', fontSize: '14px' }}>No saved addresses. <a href="/account/addresses" style={{ color: 'var(--fk-blue)', fontWeight: 600 }}>Add one in your account.</a></p>
                ) : (
                  <div className="address-options">
                    {addresses.map((addr) => (
                      <label key={addr.id} className={`address-option ${selectedAddress === String(addr.id) ? 'selected' : ''}`}>
                        <input type="radio" name="address" checked={selectedAddress === String(addr.id)} onChange={() => setSelectedAddress(String(addr.id))} />
                        <div>
                          <strong>{addr.name}</strong>
                          <p>{addr.addressLine1}, {addr.city}, {addr.state} {addr.postalCode}</p>
                          <span>{addr.phone}</span>
                        </div>
                        {addr.isDefault && <span className="default-badge">Default</span>}
                      </label>
                    ))}
                  </div>
                )}
              </div>
            </div>

            {/* Payment block */}
            <div style={{ background: '#fff', borderRadius: '4px', boxShadow: '0 2px 4px rgba(0,0,0,.08)', overflow: 'hidden' }}>
              <div style={{
                background: 'var(--fk-blue)', color: '#fff', padding: '12px 20px',
                display: 'flex', alignItems: 'center', gap: '10px',
                fontSize: '15px', fontWeight: 600,
              }}>
                <CreditCard size={18} /> Payment
              </div>
              <div style={{ padding: '20px' }}>
                <div className="payment-method">
                  <div className="payment-method-icon">UPI</div>
                  <div>
                    <strong>UPI with Cashfree</strong>
                    <p>Pay by UPI, card, or net banking in Cashfree Checkout.</p>
                  </div>
                  <Check size={20} className="check-icon" />
                </div>
              </div>
            </div>

            {error && (
              <div style={{ background: '#ffebee', color: '#c62828', padding: '14px 20px', borderRadius: '4px', fontSize: '14px', fontWeight: 500 }}>{error}</div>
            )}
          </div>

          <aside className="cart-summary checkout-summary" style={{ position: 'sticky', top: '80px' }}>
            <h3>PRICE DETAILS</h3>
            {cart.items.map((item) => (
              <div key={item.id} className="summary-item">
                <span style={{ flex: 1 }}>{item.product.name} × {item.quantity}</span>
                <strong>{formatPrice(item.unitPrice * item.quantity)}</strong>
              </div>
            ))}
            <div className="summary-divider" />
            <div className="summary-row"><span>Subtotal</span><strong>{formatPrice(cart.totalAmount)}</strong></div>
            <div className="summary-row"><span>Delivery</span><strong style={{ color: shipping === 0 ? 'var(--fk-blue)' : undefined }}>{shipping === 0 ? 'FREE' : formatPrice(shipping)}</strong></div>
            <div className="summary-divider" />
            <div className="summary-row total"><span>Total</span><strong>{formatPrice(total)}</strong></div>
            <button
              className="primary-button checkout-cta"
              onClick={handleCheckout}
              disabled={placing || !selectedAddress || loading || !cashfreeLoaded || cashfreeLoadError}
              style={{ marginTop: '16px', opacity: placing ? .7 : 1 }}
            >
              {placing ? 'Connecting to Cashfree...' : cashfreeLoadError ? 'Payment unavailable' : !cashfreeLoaded ? 'Loading payment...' : 'Pay securely'} <ArrowRight size={16} />
            </button>
            <div style={{ display: 'flex', alignItems: 'center', gap: '6px', justifyContent: 'center', marginTop: '12px', color: '#878787', fontSize: '12px' }}>
              <Shield size={14} /> Safe and Secure Payments
            </div>
          </aside>
        </div>
      </section>
    </>
  );
}
