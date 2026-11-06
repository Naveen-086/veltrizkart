'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { ArrowRight, BadgeCheck, Store } from 'lucide-react';
import { CategoryIcon } from '@/components/category-icon';
import { api } from '@/lib/api';
import type { Category, Product } from '@/types';

export default function CategoriesPage() {
  const [categories, setCategories] = useState<Category[]>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([api.categories.list(), api.products.list()])
      .then(([categoryResponse, productResponse]) => {
        setCategories(categoryResponse.data ?? []);
        setProducts(productResponse.content ?? []);
      })
      .catch((requestError) => setError(requestError instanceof Error && requestError.message !== 'Failed to fetch' ? requestError.message : 'Marketplace categories are temporarily unavailable.'))
      .finally(() => setLoading(false));
  }, []);

  const getProductCount = (category: Category) =>
    products.filter((product) => product.categoryId === String(category.id)).length;

  return (
    <section className="directory-page">
      <div className="directory-heading">
        <span className="directory-icon"><Store size={25} /></span>
        <p className="eyebrow">Discover the marketplace</p>
        <h1>Categories</h1>
        <p>Browse products from verified local shops.</p>
      </div>

      {error ? (
        <div className="empty-state"><p>{error}</p><button className="primary-button" onClick={() => window.location.reload()}>Try again</button></div>
      ) : loading ? (
        <div className="directory-grid" aria-label="Loading categories">
          {Array.from({ length: 8 }, (_, index) => <div className="directory-skeleton" key={index} />)}
        </div>
      ) : categories.length ? (
        <div className="directory-grid">
          {categories.map((category) => (
            <Link className="directory-card" href={`/products?category=${encodeURIComponent(category.slug)}`} key={category.id}>
              <span className="directory-card-icon"><CategoryIcon name={category.icon} size={24} /></span>
              <strong>{category.name}</strong>
              <span className="directory-count">{getProductCount(category)} products</span>
              <ArrowRight size={16} className="directory-arrow" />
            </Link>
          ))}
        </div>
      ) : (
        <div className="directory-empty"><BadgeCheck size={28} /><strong>No categories yet</strong><span>New categories will appear here as the marketplace grows.</span><Link href="/products">Browse products <ArrowRight size={15} /></Link></div>
      )}
    </section>
  );
}