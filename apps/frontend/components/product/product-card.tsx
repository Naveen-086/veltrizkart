'use client';

import Link from 'next/link';
import { Heart, ArrowRight, Package, Star, BadgeCheck } from 'lucide-react';
import { useState, useEffect, useRef } from 'react';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { addToCart } from '@/store/appSlice';
import { getWishlistStorageKey, moveLegacyStorageToGuest } from '@/lib/personal-storage';
import type { Product } from '@/types';
import { formatPrice } from '@/lib/format';
import { useAppFeedback } from '@/lib/app-feedback';

export function ProductCard({ product }: { product: Product }) {
  const [liked, setLiked] = useState(false);
  const dispatch = useAppDispatch();
  const userId = useAppSelector((state) => state.app.auth.user?.id ?? null);
  const isSessionRestored = useAppSelector((state) => state.app.auth.isSessionRestored);
  const feedback = useAppFeedback();
  const wishlistReadErrorReported = useRef(false);
  const wishlistStorageKey = getWishlistStorageKey(userId);
  const primaryImage = product.images?.find((i) => i.isPrimary) ?? product.images?.[0];
  const discount = product.compareAtPrice ? Math.round(((product.compareAtPrice - product.price) / product.compareAtPrice) * 100) : 0;
  const stock = product.stock ?? 0;

  useEffect(() => {
    setLiked(false);
    if (!isSessionRestored) return;

    try {
      if (!userId && localStorage.getItem('token')) return;
      if (!userId) moveLegacyStorageToGuest('veltrizkart_wishlist', wishlistStorageKey);
      const saved = localStorage.getItem(wishlistStorageKey);
      if (saved) {
        const wishlist: unknown = JSON.parse(saved);
        if (!Array.isArray(wishlist) || !wishlist.every((id) => typeof id === 'string')) {
          throw new Error('Saved wishlist data is invalid.');
        }
        if (wishlist.includes(product.id)) setLiked(true);
      }
    } catch (error) {
      if (!wishlistReadErrorReported.current) {
        wishlistReadErrorReported.current = true;
        feedback.error(
          'Could not read your wishlist',
          error instanceof Error ? error.message : 'Try refreshing the page.',
        );
      }
    }
  }, [feedback, isSessionRestored, product.id, userId, wishlistStorageKey]);

  const handleLike = (e: React.MouseEvent) => {
    e.preventDefault();
    if (!isSessionRestored) return;
    const newLiked = !liked;
    try {
      if (!userId && localStorage.getItem('token')) return;
      if (!userId) moveLegacyStorageToGuest('veltrizkart_wishlist', wishlistStorageKey);
      const saved = localStorage.getItem(wishlistStorageKey);
      const parsed: unknown = saved ? JSON.parse(saved) : [];
      if (!Array.isArray(parsed) || !parsed.every((id) => typeof id === 'string')) {
        throw new Error('Saved wishlist data is invalid.');
      }
      let arr = parsed.filter((id): id is string => typeof id === 'string');
      if (newLiked && !arr.includes(product.id)) {
        arr.push(product.id);
      } else if (!newLiked) {
        arr = arr.filter(id => id !== product.id);
      }
      localStorage.setItem(wishlistStorageKey, JSON.stringify(arr));
      setLiked(newLiked);
      window.dispatchEvent(new Event('wishlist_updated'));
    } catch (error) {
      feedback.error(
        'Could not update your wishlist',
        error instanceof Error ? error.message : 'Please try again.',
      );
    }
  };

  const handleAdd = (e: React.MouseEvent) => {
    e.preventDefault();
    dispatch(addToCart({ product, quantity: 1 }));
    feedback.cartAdded(product);
  };

  return (
    <article className="product-card">
      <Link href={`/products/${product.slug}`} className="product-image" style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', background: '#fff', padding: '16px' }}>
        {primaryImage ? (
          <img src={primaryImage.url} alt={product.name} style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
        ) : (
          <div style={{
            width: '100%',
            height: '100%',
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            justifyContent: 'center',
            gap: 8,
            color: '#bdbdbd',
            background: '#fafafa',
            borderRadius: '4px',
          }}>
            <Package size={40} strokeWidth={1} />
            <span style={{ fontSize: 12, fontWeight: 500, textAlign: 'center', padding: '0 8px', lineHeight: 1.4 }}>{product.name}</span>
          </div>
        )}
        {discount > 0 && <span className="product-badge">{discount}% off</span>}
        {stock <= 5 && stock > 0 && <span className="product-badge low-stock">Low stock</span>}
        {stock === 0 && <span className="product-badge sold-out">Sold out</span>}
        <button className={`heart-button ${liked ? 'liked' : ''}`} onClick={handleLike} aria-label="Add to wishlist" disabled={!isSessionRestored}>
          <Heart size={16} fill={liked ? 'currentColor' : 'none'} />
        </button>
        <button
          className="quick-add"
          onClick={handleAdd}
          disabled={stock === 0}
        >
          {stock === 0 ? 'Out of Stock' : 'Add to Cart'} <ArrowRight size={14} />
        </button>
      </Link>
      <div className="product-info">
        <div>
          <p className="product-category">{product.categoryName}</p>
          {product.isApproved && <span className="product-verified-badge"><BadgeCheck size={13} /> Verified by VeltrizKart</span>}
          <Link href={`/products/${product.slug}`}><h3>{product.name}</h3></Link>
          {(product.rating ?? 0) > 0 && (
            <div style={{
              display: 'inline-flex', alignItems: 'center', gap: '4px',
              background: 'var(--fk-blue)', color: '#fff', borderRadius: '3px',
              padding: '2px 6px', fontSize: '12px', fontWeight: 600, marginTop: '4px',
            }}>
              {product.rating} <Star size={10} fill="#fff" />
              <span style={{ color: 'rgba(255,255,255,.7)', marginLeft: '2px' }}>({product.reviewCount})</span>
            </div>
          )}
        </div>
        <div className="product-price">
          <strong>{formatPrice(product.price)}</strong>
          {product.compareAtPrice && <del>{formatPrice(product.compareAtPrice)}</del>}
          {discount > 0 && <span style={{ color: 'var(--fk-blue)', fontSize: '13px', fontWeight: 600 }}>{discount}% off</span>}
        </div>
      </div>
    </article>
  );
}
