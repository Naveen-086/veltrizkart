'use client';

import { useEffect, useState } from 'react';
import { useSearchParams } from 'next/navigation';
import { Search, X, Package } from 'lucide-react';
import { api } from '@/lib/api';
import type { Product, Category, PaginatedResponse } from '@/types';
import { ProductCard } from '@/components/product/product-card';

export default function ProductsPageClient() {
  const searchParams = useSearchParams();
  const [products, setProducts] = useState<Product[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [search, setSearch] = useState(searchParams.get('search') ?? '');
  const [selectedCategory, setSelectedCategory] = useState(searchParams.get('category') ?? 'all');
  const [sort, setSort] = useState(searchParams.get('sort') ?? 'featured');
  const [showFilters, setShowFilters] = useState(false);
  const [loadError, setLoadError] = useState('');
  const [requestVersion, setRequestVersion] = useState(0);
  const [categoryLoadError, setCategoryLoadError] = useState('');
  const [categoryRequestVersion, setCategoryRequestVersion] = useState(0);

  useEffect(() => {
    const cat = searchParams.get('category');
    const s = searchParams.get('search');
    if (cat) setSelectedCategory(cat);
    if (s) setSearch(s);
  }, [searchParams]);

  useEffect(() => {
    setLoading(true);
    setLoadError('');
    api.products.list({ page, category: selectedCategory, search, sort }).then((res: PaginatedResponse<Product>) => {
      setProducts(res.content);
      setTotalPages(res.totalPages);
    }).catch((error) => {
      setLoadError(error instanceof Error && error.message !== 'Failed to fetch' ? error.message : 'The marketplace catalog is temporarily unavailable.');
    }).finally(() => setLoading(false));
  }, [page, selectedCategory, search, sort, requestVersion]);

  useEffect(() => {
    setCategoryLoadError('');
    api.categories.list().then((res) => setCategories(res.data)).catch((error: unknown) => {
      setCategoryLoadError(error instanceof Error ? error.message : 'Could not load marketplace categories.');
    });
  }, [categoryRequestVersion]);

  return (
    <>
      <section className="listing-heading">
        <span className="directory-icon"><Package size={24} /></span>
        <p className="eyebrow">The marketplace</p>
        <h1>Products</h1>
        <p>Browse approved products from verified local shops.</p>
      </section>

      <section className="listing-results">
        {/* Category filter tabs */}
        <div style={{ borderBottom: '1px solid #f0f0f0', marginBottom: '16px', paddingBottom: '0' }}>
            {categoryLoadError && (
              <div role="alert" style={{ padding: '8px 12px', color: '#b91c1c' }}>
                {categoryLoadError}{' '}
                <button onClick={() => setCategoryRequestVersion((version) => version + 1)}>Retry</button>
              </div>
            )}
            <div className="filter-tabs" style={{ gap: '0' }}>
            <button className={selectedCategory === 'all' ? 'active' : ''} onClick={() => { setSelectedCategory('all'); setPage(0); }}>All</button>
            {categories.map((cat) => (
              <button key={cat.id} className={selectedCategory === cat.slug ? 'active' : ''} onClick={() => { setSelectedCategory(cat.slug); setPage(0); }}>{cat.name}</button>
            ))}
          </div>
        </div>

        {/* Toolbar: sort + search */}
        <div style={{
          display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '16px',
          padding: '10px 0', marginBottom: '12px', flexWrap: 'wrap',
        }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '16px', flexWrap: 'wrap' }}>
            {['featured', 'price-asc', 'price-desc', 'newest'].map((s) => (
              <button key={s} onClick={() => { setSort(s); setPage(0); }} style={{
                background: sort === s ? 'var(--fk-blue)' : 'none',
                color: sort === s ? '#fff' : '#202a25',
                border: 0, borderRadius: '3px', cursor: 'pointer', fontSize: '13px',
                fontWeight: sort === s ? 600 : 400, padding: '6px 16px', transition: 'all .2s',
              }}>
                {s === 'featured' ? 'Relevance' : s === 'price-asc' ? 'Price — Low to High' : s === 'price-desc' ? 'Price — High to Low' : 'Newest First'}
              </button>
            ))}
          </div>
          <div className="search-box" style={{ maxWidth: '300px' }}>
            <Search size={16} />
            <input value={search} onChange={(e) => { setSearch(e.target.value); setPage(0); }} placeholder="Search products" aria-label="Search" />
            {search && <button onClick={() => setSearch('')} aria-label="Clear"><X size={14} /></button>}
          </div>
        </div>

        {/* Products */}
        {loading ? (
          <div className="product-grid">
            {Array.from({ length: 8 }).map((_, i) => (
              <div key={i} className="product-card" style={{ padding: '16px' }}>
                <div className="skeleton-image" style={{ aspectRatio: '1', borderRadius: '4px' }}></div>
                <div className="skeleton-line" />
                <div className="skeleton-line short" />
              </div>
            ))}
          </div>
        ) : loadError ? (
          <div className="empty-state">
            <Package size={28} />
            <p>{loadError}</p>
            <button className="primary-button" onClick={() => setRequestVersion((version) => version + 1)}>Retry</button>
          </div>
        ) : products.length === 0 ? (
          <div className="empty-state">
            <Search size={28} />
            <p>No products found</p>
            <span style={{ color: '#878787', fontSize: '14px' }}>Try changing your search or category filter</span>
            <button onClick={() => { setSearch(''); setSelectedCategory('all'); }} style={{
              padding: '10px 24px', background: 'var(--fk-blue)', color: 'white',
              borderRadius: '3px', marginTop: '8px', border: 'none', fontSize: '14px',
              fontWeight: 600, cursor: 'pointer',
            }}>Clear All Filters</button>
          </div>
        ) : (
          <div className="product-grid">
            {products.map((product) => <ProductCard key={product.id} product={product} />)}
          </div>
        )}

        {!loading && totalPages > 1 && (
          <div className="pagination">
            <button disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
            <span>Page {page + 1} of {totalPages}</span>
            <button disabled={page >= totalPages - 1} onClick={() => setPage(page + 1)}>Next</button>
          </div>
        )}
      </section>
    </>
  );
}
