import { Suspense } from 'react';
import ProductsPageClient from './products-page-client';

export default function ProductsPage() {
  return (
    <Suspense fallback={<section className="listing-results" aria-busy="true">Loading products...</section>}>
      <ProductsPageClient />
    </Suspense>
  );
}
