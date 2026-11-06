'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { Heart } from 'lucide-react';
import { api } from '@/lib/api';
import type { Product } from '@/types';
import { ProductCard } from '@/components/product/product-card';

export default function WishlistPage() {
  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadWishlist = () => {
    setLoading(true);
    setError('');
    try {
      const saved = localStorage.getItem('veltrizkart_wishlist');
      const likedIds: string[] = saved ? JSON.parse(saved) : [];

      if (likedIds.length > 0) {
        api.products.list().then(res => {
          setProducts(res.content.filter(p => likedIds.includes(p.id)));
          setLoading(false);
        }).catch((requestError: unknown) => {
          setError(requestError instanceof Error ? requestError.message : 'Could not load your wishlist.');
          setLoading(false);
        });
      } else {
        setProducts([]);
        setLoading(false);
      }
    } catch {
      setError('Your saved wishlist could not be read. Try refreshing the page.');
      setLoading(false);
    }
  };

  useEffect(() => {
    loadWishlist();

    const handleUpdate = () => {
      loadWishlist();
    };

    window.addEventListener('wishlist_updated', handleUpdate);
    return () => window.removeEventListener('wishlist_updated', handleUpdate);
  }, []);

  return (
    <section className="section" style={{ minHeight: '60vh' }}>
      <div className="section-heading">
        <h2>My Wishlist ({products.length})</h2>
      </div>

      {loading ? (
        <div className="product-grid">
          {[1,2,3,4].map(i => <div key={i} className="skeleton-card" style={{ height: 320 }} />)}
        </div>
      ) : error ? (
        <div className="empty-state">
          <p>{error}</p>
          <button className="primary-button" onClick={loadWishlist}>Try again</button>
        </div>
      ) : products.length === 0 ? (
        <div className="empty-state">
          <Heart size={48} style={{ color: '#bdbdbd' }} />
          <p>Empty Wishlist</p>
          <span style={{ color: '#878787', fontSize: '14px' }}>You have no items in your wishlist. Start adding!</span>
          <Link href="/products" className="primary-button" style={{ marginTop: '16px' }}>Explore Products</Link>
        </div>
      ) : (
        <div className="product-grid">
          {products.map(product => (
            <ProductCard key={product.id} product={product} />
          ))}
        </div>
      )}
    </section>
  );
}
