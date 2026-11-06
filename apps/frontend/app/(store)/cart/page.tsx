'use client';

import Link from 'next/link';
import { Minus, Plus, X, ShoppingCart, ArrowRight, Truck, Shield, Tag } from 'lucide-react';
import { useAppSelector, useAppDispatch } from '@/store/hooks';
import { updateCartQuantity, removeFromCart, clearCart } from '@/store/appSlice';
import { api } from '@/lib/api';
import { formatPrice } from '@/lib/format';

export default function CartPage() {
  const cart = useAppSelector((s) => s.app.cart);
  const dispatch = useAppDispatch();
  const shipping = cart.totalAmount >= 1999 ? 0 : 99;

  return (
    <section className="section" style={{ maxWidth: '1400px', margin: '0 auto', padding: '16px' }}>
      <div style={{ marginBottom: '16px' }}>
        <h2 style={{ fontSize: '20px', fontWeight: 600, margin: '0 0 4px' }}>Shopping Cart</h2>
        <p style={{ color: '#878787', fontSize: '14px', margin: 0 }}>{cart.items.length} item{cart.items.length !== 1 ? 's' : ''} in your cart</p>
      </div>

      {cart.items.length === 0 ? (
        <div className="empty-state" style={{ padding: '80px 24px' }}>
          <ShoppingCart size={48} style={{ color: '#bdbdbd' }} />
          <p>Your cart is empty</p>
          <span style={{ color: '#878787', fontSize: '14px' }}>Add items from the shop to get started</span>
          <Link href="/products" className="primary-button" style={{ marginTop: '16px' }}>
            Start Shopping <ArrowRight size={16} />
          </Link>
        </div>
      ) : (
        <div className="cart-layout">
          <div className="cart-items">
            {cart.items.map((item) => {
              const imgUrl = item.product.images?.[0]?.url ?? (item.product as any).imageUrls?.[0] ?? '';
              return (
                <div key={item.id} className="cart-row">
                  <div className="cart-row-image">
                    {imgUrl ? <img src={imgUrl} alt={item.product.name} /> : <ShoppingCart size={24} style={{ color: '#bdbdbd' }} />}
                  </div>
                  <div className="cart-row-info">
                    <p className="product-category">{item.product.categoryName}</p>
                    <Link href={`/products/${item.product.slug}`}><h3>{item.product.name}</h3></Link>
                    <span>{formatPrice(item.unitPrice)}</span>
                    {item.product.compareAtPrice && item.product.compareAtPrice > item.unitPrice && (
                      <span style={{ marginLeft: '8px', color: 'var(--fk-blue)', fontSize: '12px', fontWeight: 600 }}>
                        {Math.round(((item.product.compareAtPrice - item.unitPrice) / item.product.compareAtPrice) * 100)}% off
                      </span>
                    )}
                  </div>
                  <div className="cart-row-qty">
                    <button onClick={() => dispatch(updateCartQuantity({ itemId: item.id, quantity: item.quantity - 1 }))} aria-label="Decrease"><Minus size={14} /></button>
                    <span>{item.quantity}</span>
                    <button onClick={() => dispatch(updateCartQuantity({ itemId: item.id, quantity: Math.min(item.product.stock, item.quantity + 1) }))} aria-label="Increase"><Plus size={14} /></button>
                  </div>
                  <strong className="cart-row-total">{formatPrice(item.unitPrice * item.quantity)}</strong>
                  <button className="cart-row-remove" onClick={() => dispatch(removeFromCart(item.id))} aria-label="Remove"><X size={18} /></button>
                </div>
              );
            })}
            <div style={{ padding: '12px 24px', borderTop: '1px solid #f0f0f0' }}>
              <button className="text-link" onClick={() => dispatch(clearCart())}>Remove All Items</button>
            </div>
          </div>

          <aside className="cart-summary">
            <h3>PRICE DETAILS</h3>
            <div className="summary-row"><span>Price ({cart.items.length} item{cart.items.length !== 1 ? 's' : ''})</span><strong>{formatPrice(cart.totalAmount)}</strong></div>
            <div className="summary-row"><span>Delivery Charges</span><strong style={{ color: shipping === 0 ? 'var(--fk-blue)' : undefined }}>{shipping === 0 ? 'FREE' : formatPrice(shipping)}</strong></div>
            <div className="summary-divider" />
            <div className="summary-row total"><span>Total Amount</span><strong>{formatPrice(cart.totalAmount + shipping)}</strong></div>
            {shipping === 0 && (
              <div style={{ background: 'var(--fk-blue-light)', borderRadius: '4px', padding: '10px 14px', marginTop: '12px', fontSize: '13px', color: 'var(--fk-blue-dark)', fontWeight: 500, display: 'flex', alignItems: 'center', gap: '8px' }}>
                <Truck size={16} /> You saved ₹99 on delivery!
              </div>
            )}
            <Link href="/checkout" className="primary-button checkout-cta" style={{ marginTop: '16px' }}>
              Place Order <ArrowRight size={16} />
            </Link>
            <div style={{ display: 'flex', justifyContent: 'center', gap: '16px', marginTop: '16px', padding: '12px 0', borderTop: '1px solid #f0f0f0' }}>
              <span style={{ display: 'flex', alignItems: 'center', gap: '4px', fontSize: '11px', color: '#878787' }}><Shield size={12} /> Secure</span>
              <span style={{ display: 'flex', alignItems: 'center', gap: '4px', fontSize: '11px', color: '#878787' }}><Tag size={12} /> Best Price</span>
            </div>
          </aside>
        </div>
      )}
    </section>
  );
}
