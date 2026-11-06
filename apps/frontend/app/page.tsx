'use client';

import { useMemo, useState, useEffect, useCallback } from 'react';
import Link from 'next/link';
import { ArrowRight, ChevronDown, Heart, Search, Star, X, Package, BadgeCheck, ShieldCheck, Wallet, Truck, Store } from 'lucide-react';
import { StoreHeader } from '@/components/layout/store-header';
import { StoreFooter } from '@/components/layout/store-footer';
import { CategoryIcon } from '@/components/category-icon';
import { api } from '@/lib/api';
import type { Product, Category } from '@/types';
import { useAppDispatch } from '@/store/hooks';
import { addToCart } from '@/store/appSlice';
import { useAppFeedback } from '@/lib/app-feedback';
import styles from './home.module.css';

export default function Home() {
  const [products, setProducts] = useState<Product[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [liked, setLiked] = useState<string[]>([]);
  const [query, setQuery] = useState('');
  const [activeCategory, setActiveCategory] = useState('All');
  const [sortOrder, setSortOrder] = useState<'featured' | 'price-low' | 'price-high'>('featured');
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [loadAttempt, setLoadAttempt] = useState(0);
  const dispatch = useAppDispatch();
  const feedback = useAppFeedback();

  useEffect(() => {
    async function fetchData() {
      setLoadError('');
      try {
        const [prodRes, catRes] = await Promise.all([
          api.products.list(),
          api.categories.list()
        ]);
        // Only show approved and active products
        setProducts(prodRes.content.filter(p => p.isApproved && p.isActive));
        setCategories(catRes.data || []);
      } catch (err) {
        console.error('Failed to fetch data', err);
        setLoadError('The marketplace catalog is temporarily unavailable. Please try again.');
      } finally {
        setLoading(false);
      }
    }
    fetchData();
  }, [loadAttempt]);

  const filteredProducts = useMemo(() => {
    const q = query.trim().toLowerCase();
    const list = products.filter((p) => {
      const catMatch = activeCategory === 'All' || p.categoryName === activeCategory;
      const qMatch = !q || `${p.name} ${p.categoryName}`.toLowerCase().includes(q);
      return catMatch && qMatch;
    });
    return [...list].sort((a, b) =>
      sortOrder === 'price-low' ? a.price - b.price :
      sortOrder === 'price-high' ? b.price - a.price :
      Number(a.id) - Number(b.id)
    );
  }, [activeCategory, query, sortOrder, products]);

  const handleAddToCart = useCallback((product: Product) => {
    dispatch(addToCart({ product, quantity: 1 }));
    feedback.cartAdded(product);
  }, [dispatch, feedback]);

  const toggleLike = (id: string) => {
    setLiked((items) => items.includes(id) ? items.filter((i) => i !== id) : [...items, id]);
  };

  const getDiscount = (product: Product) => {
    if (product.compareAtPrice && product.compareAtPrice > product.price) {
      return Math.round(((product.compareAtPrice - product.price) / product.compareAtPrice) * 100);
    }
    return 0;
  };

  return (
    <main className="site-shell">
      <StoreHeader />

      <section className={styles.hero}>
        <div className={styles.heroInner}>
          <div className={styles.heroContent}>
            <p className={styles.heroKicker}><BadgeCheck size={15} /> Verified local shops. Better quality.</p>
            <h1 className={styles.heroTitle}>Your neighborhood<br />shops, <em>online.</em></h1>
            <p className={styles.heroPromise}>Better Quality at Best Price</p>
            <p className={styles.heroCopy}>VeltrizKart connects you with verified local shops offering quality products at fair prices. Shop from your community and get reliable delivery.</p>
            <div className={styles.heroActions}>
              <a className={styles.primaryCta} href="#shop">Start Shopping <ArrowRight size={17} /></a>
            </div>
          </div>
          <div className={styles.heroFeatures} aria-label="Marketplace benefits">
            <article className={styles.featureCard}><Store size={24} /><strong>Shop Products</strong><span>Browse verified products from local shops.</span></article>
            <article className={`${styles.featureCard} ${styles.featureDark}`}><ShieldCheck size={24} /><strong>Verified Sellers</strong><span>Every shop is reviewed and approved.</span></article>
            <article className={`${styles.featureCard} ${styles.featureGreen}`}><Wallet size={24} /><strong>Fair Pricing</strong><span>Transparent prices with no hidden markups.</span></article>
            <article className={styles.featureCard}><Truck size={24} /><strong>Local Delivery</strong><span>Shops handle packaging and courier delivery.</span></article>
          </div>
        </div>
      </section>

      <section className={styles.metrics} aria-label="Marketplace at a glance">
        <div><strong>{categories.length}</strong><span>Active categories</span></div>
        <div><strong>{products.length}</strong><span>Approved products</span></div>
        <div><strong>Reviewed</strong><span>Seller onboarding</span></div>
        <div><strong>Secure</strong><span>Customer checkout</span></div>
      </section>

      <section className={styles.trustSection} aria-label="How the marketplace works">
        <div className={styles.trustHeading}><span>Shop with confidence</span><h2>Built around trust</h2></div>
        <div className={styles.trustCards}>
          <article><span><ShieldCheck size={21} /></span><strong>Verified Sellers</strong><p>Every shop is reviewed before joining the marketplace.</p></article>
          <article><span><BadgeCheck size={21} /></span><strong>Quality Products</strong><p>Products go through a review and approval process before listing.</p></article>
          <article><span><Wallet size={21} /></span><strong>Transparent Pricing</strong><p>Prices are set by sellers and shown clearly before checkout.</p></article>
          <article><span><Truck size={21} /></span><strong>Local Fulfillment</strong><p>Local shops arrange packaging and courier delivery.</p></article>
        </div>
      </section>

      <section className={styles.categorySection} aria-label="Shop by category">
        <div className={styles.sectionHead}><div><p>Explore the marketplace</p><h2>Shop by Category</h2><span>Explore products across our verified categories</span></div><Link href="/categories">View All <ArrowRight size={15} /></Link></div>
        <div className={styles.categoryGrid}>
          {categories.slice(0, 10).map((category) => (
            <Link key={category.id} href={`/products?category=${encodeURIComponent(category.slug)}`} className={styles.categoryCard}>
              <span><CategoryIcon name={category.icon} size={24} /></span><strong>{category.name}</strong>
            </Link>
          ))}
          {!loading && categories.length === 0 && <p className={styles.emptyMessage}>{loadError ? 'Marketplace categories are temporarily unavailable.' : 'Categories will appear here as they are added to the marketplace.'}</p>}
        </div>
      </section>

      {/* ── Products Section ───────────────────── */}
      <section className="product-section" id="shop">
        <div className="search-row">
          <div className="search-box">
            <Search size={17} />
            <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search products..." aria-label="Search products" />
            {query && <button onClick={() => setQuery('')} aria-label="Clear search"><X size={15} /></button>}
          </div>
          <button
            className="sort-button"
            aria-label={`Sort products: ${sortOrder === 'featured' ? 'Relevance' : sortOrder === 'price-low' ? 'Price low to high' : 'Price high to low'}`}
            onClick={() => setSortOrder((o) => o === 'featured' ? 'price-low' : o === 'price-low' ? 'price-high' : 'featured')}
          >
            Sort by <strong>{sortOrder === 'featured' ? 'Relevance' : sortOrder === 'price-low' ? 'Price — Low to High' : 'Price — High to Low'}</strong>
            <ChevronDown size={14} />
          </button>
        </div>
        <div className="section-heading" style={{ paddingBottom: '12px', borderBottom: '1px solid #f0f0f0' }}>
          <div>
            <h2 style={{ fontSize: '22px' }}>
              {activeCategory === 'All' ? 'Best of VeltrizKart' : activeCategory}
            </h2>
          </div>
        </div>

        {loading ? (
          <div className="product-grid">
            {[1, 2, 3, 4, 5, 6, 7, 8].map(i => (
              <div key={i} className="product-card" style={{ padding: '16px' }}>
                <div className="skeleton-image" style={{ aspectRatio: '1/1', borderRadius: '4px' }}></div>
                <div style={{ padding: '12px 0' }}>
                  <div className="skeleton-line short"></div>
                  <div className="skeleton-line"></div>
                  <div className="skeleton-line short" style={{ marginTop: '8px' }}></div>
                </div>
              </div>
            ))}
          </div>
        ) : loadError ? (
          <div className="empty-state" style={{ margin: '20px 0' }}>
            <Package size={32} />
            <p>{loadError}</p>
            <button className="primary-button" onClick={() => { setLoading(true); setLoadAttempt((attempt) => attempt + 1); }}>Try again</button>
          </div>
        ) : (
          <>
            <div className="product-grid">
              {filteredProducts.map((product) => {
                const discount = getDiscount(product);
                return (
                  <article className="product-card" key={product.id}>
                    <Link href={`/products/${product.slug}`} className="product-image" style={{
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      background: '#fff',
                      padding: '16px',
                    }}>
                      {product.images && product.images.length > 0 ? (
                        <img src={product.images[0].url} alt={product.name} style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
                      ) : (
                        <div style={{
                          width: '100%', height: '100%', display: 'flex', alignItems: 'center',
                          justifyContent: 'center', color: '#bdbdbd', fontSize: '14px',
                          background: '#fafafa', borderRadius: '4px', flexDirection: 'column', gap: '8px',
                        }}>
                          <Package size={40} strokeWidth={1} />
                          <span style={{ fontSize: '12px' }}>{product.name}</span>
                        </div>
                      )}
                      {discount > 0 && <span className="product-badge">{discount}% off</span>}
                      {product.stock <= 5 && product.stock > 0 && <span className="product-badge low-stock">Low stock</span>}
                      {product.stock === 0 && <span className="product-badge sold-out">Sold out</span>}
                      <button className={`heart-button ${liked.includes(product.id) ? 'liked' : ''}`} onClick={(e) => { e.preventDefault(); toggleLike(product.id); }} aria-label={`Add ${product.name} to wishlist`}>
                        <Heart size={16} fill={liked.includes(product.id) ? 'currentColor' : 'none'} />
                      </button>
                      <button className="quick-add" onClick={(e) => { e.preventDefault(); handleAddToCart(product); }}>
                        Add to Cart <ArrowRight size={14} />
                      </button>
                    </Link>
                    <div className="product-info">
                      <div>
                        <p className="product-category">{product.categoryName || 'Uncategorized'}</p>
                        {product.isApproved && <span className="product-verified-badge"><BadgeCheck size={13} /> Verified by VeltrizKart</span>}
                        <Link href={`/products/${product.slug}`}>
                          <h3>{product.name}</h3>
                        </Link>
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
                        <strong>₹{product.price.toLocaleString('en-IN')}</strong>
                        {product.compareAtPrice && <del>₹{product.compareAtPrice.toLocaleString('en-IN')}</del>}
                        {discount > 0 && <span style={{ color: 'var(--fk-blue)', fontSize: '13px', fontWeight: 600 }}>{discount}% off</span>}
                      </div>
                    </div>
                  </article>
                );
              })}
            </div>
            {filteredProducts.length === 0 && (
              <div className="empty-state" style={{ margin: '20px 0' }}>
                <Search size={32} />
                <p>No products found</p>
                <span style={{ color: '#878787', fontSize: '14px' }}>Try adjusting your search or filter</span>
                <button onClick={() => { setQuery(''); setActiveCategory('All'); }} style={{
                  padding: '10px 24px', background: 'var(--fk-blue)', color: 'white',
                  borderRadius: '3px', marginTop: '12px', border: 'none', fontSize: '14px',
                  fontWeight: 600, cursor: 'pointer',
                }}>Clear filters</button>
              </div>
            )}
          </>
        )}
      </section>

      <StoreFooter />

    </main>
  );
}
