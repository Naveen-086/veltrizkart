'use client';

import { Fragment, useEffect, useState } from 'react';
import { Check, X, Clock, Images, Plus, Trash2, ChevronDown, Search } from 'lucide-react';
import { api } from '@/lib/api';
import type { Product } from '@/types';
import { formatPrice, formatDate } from '@/lib/format';
import { useAppFeedback } from '@/lib/app-feedback';

const STATUS_CLASSES: Record<string, string> = {
  APPROVED:             'bg-blue-100 text-blue-700',
  SUBMITTED_FOR_REVIEW: 'bg-amber-100 text-amber-700',
  REJECTED:             'bg-red-100 text-red-700',
};

export default function AdminProductsPage() {
  const feedback = useAppFeedback();
  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState<'all' | 'pending' | 'approved' | 'rejected' | 'low-stock'>('all');
  const [search, setSearch] = useState('');
  const [lowStockThreshold, setLowStockThreshold] = useState(5);
  const [detailsPanel, setDetailsPanel] = useState<string | null>(null);
  const [imagePanel, setImagePanel] = useState<string | null>(null);   // product id
  const [imageUrl, setImageUrl] = useState('');
  const [uploadMsg, setUploadMsg] = useState('');
  const [rejecting, setRejecting] = useState<string | null>(null);
  const [rejectReason, setRejectReason] = useState('');

  useEffect(() => {
    void loadProducts();
    api.admin.getLowStockThreshold()
      .then(response => setLowStockThreshold(response.data))
      .catch(error => feedback.error('Could not load inventory threshold', error instanceof Error ? error.message : 'Please try again.'));
  }, []);

  const loadProducts = async () => {
    try {
      const res = await api.admin.getProducts();
      setProducts(res.data);
    } catch (error) {
      feedback.error('Could not load products', error instanceof Error ? error.message : 'Please try again.');
    } finally { setLoading(false); }
  };

  const handleApprove = async (id: string) => {
    try {
      await api.products.approve(id);
      setProducts(ps => ps.map(p => p.id === id ? { ...p, status: 'APPROVED', isApproved: true, isActive: true } : p));
      feedback.success('Product approved');
    } catch (error) {
      feedback.error('Could not approve product', error instanceof Error ? error.message : 'Please try again.');
    }
  };

  const handleReject = async (id: string) => {
    const reason = rejectReason.trim() || 'Rejected by admin';
    try {
      await api.products.reject(id, reason);
      setProducts(ps => ps.map(p => p.id === id ? { ...p, status: 'REJECTED', isApproved: false, isActive: false, rejectionReason: reason } : p));
      setRejecting(null);
      setRejectReason('');
      feedback.success('Product rejected');
    } catch (error) {
      feedback.error('Could not reject product', error instanceof Error ? error.message : 'Please try again.');
    }
  };

  const handleSuspend = async (id: string) => {
    if (await feedback.confirm('Hide this product from customers?', 'Suspend product')) {
      try {
      await api.products.suspendByAdmin(id);
      loadProducts();
        feedback.success('Product suspended');
      } catch (error) {
        feedback.error('Could not suspend product', error instanceof Error ? error.message : 'Please try again.');
      }
    }
  };

  const handleActivate = async (id: string) => {
    if (await feedback.confirm('Make this product visible to customers?', 'Activate product')) {
      try {
      await api.products.activateByAdmin(id);
      loadProducts();
        feedback.success('Product activated');
      } catch (error) {
        feedback.error('Could not activate product', error instanceof Error ? error.message : 'Please try again.');
      }
    }
  };

  const handleHardDelete = async (id: string) => {
    if (await feedback.confirm('Permanently delete this product? This cannot be undone.', 'Delete product')) {
      try {
      await api.products.hardDeleteByAdmin(id);
      loadProducts();
        feedback.success('Product deleted');
      } catch (error) {
        feedback.error('Could not delete product', error instanceof Error ? error.message : 'Please try again.');
      }
    }
  };

  const filtered = products.filter(p => {
    const matchesStatus = filter === 'all'
      || (filter === 'pending' && (p.status === 'SUBMITTED_FOR_REVIEW' || (p.status as string) === 'PENDING'))
      || (filter === 'approved' && p.status === 'APPROVED')
      || (filter === 'rejected' && p.status === 'REJECTED')
      || (filter === 'low-stock' && p.stock <= lowStockThreshold);
    const query = search.trim().toLowerCase();
    const matchesSearch = !query || [p.name, p.sellerName, p.categoryName, p.slug, p.id]
      .some(value => value?.toLowerCase().includes(query));
    return matchesStatus && matchesSearch;
  });

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div><h1>Products</h1><p>Review every product, inspect seller and inventory details, and manage visibility.</p></div>
      </div>
      <div className="form-field" style={{ maxWidth: 480, marginBottom: 16 }}>
        <label htmlFor="admin-product-search">Search products, sellers, categories, or product IDs</label>
        <div className="input-with-icon"><Search size={16} /><input id="admin-product-search" value={search} onChange={event => setSearch(event.target.value)} placeholder="Search inventory" /></div>
      </div>
      <div className="filter-tabs admin-filter-tabs">
        {(['all', 'pending', 'approved', 'rejected', 'low-stock'] as const).map(f => (
          <button key={f} className={filter === f ? 'active' : ''} onClick={() => setFilter(f)}>
            {f === 'pending' ? 'Pending Review' : f === 'low-stock' ? `Low stock (≤ ${lowStockThreshold})` : f.charAt(0).toUpperCase() + f.slice(1)}
          </button>
        ))}
      </div>
      <p className="muted" role="status">Showing {filtered.length} of {products.length} products, including inactive and rejected listings.</p>

      {loading ? <div className="skeleton-card" style={{ height: 300 }} /> : (
        <div className="admin-card">
          <div className="admin-table-wrap">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Product</th><th>Seller</th><th>Price</th><th>Stock</th>
                  <th>Status</th><th>Created</th><th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((p) => (
                  <Fragment key={p.id}>
                    <tr>
                      <td>
                        <div className="admin-product-cell">
                          {p.images?.[0] && <img src={p.images[0].url} alt="" />}
                          <div>
                            <strong>{p.name}</strong>
                            <span>Product ID: {p.id} · {p.categoryName || 'Uncategorized'}</span>
                            {p.images?.length > 0 && (
                              <span style={{ fontSize: 11, color: '#6b7280' }}>{p.images.length} image{p.images.length !== 1 ? 's' : ''}</span>
                            )}
                          </div>
                        </div>
                      </td>
                      <td>
                        <strong>{p.sellerName || 'Unknown seller'}</strong>
                        <span style={{ display: 'block', fontSize: 12, color: '#6b7280' }}>Seller ID: {p.sellerId || '—'}</span>
                      </td>
                      <td>{formatPrice(p.price)}</td>
                      <td><span className={p.stock <= lowStockThreshold ? 'status-badge bg-amber-100 text-amber-700' : ''}>{p.stock}</span></td>
                      <td>
                        <span className={`status-badge ${STATUS_CLASSES[p.status] ?? 'bg-gray-100 text-gray-700'}`}>
                          {p.status === 'SUBMITTED_FOR_REVIEW' ? 'Pending Review' : p.status}
                        </span>
                        {!p.isActive && <span className="status-badge bg-gray-100 text-gray-700" style={{ marginLeft: 4 }}>Hidden</span>}
                      </td>
                      <td>{formatDate(p.createdAt)}</td>
                      <td>
                        <div className="admin-row-actions">
                          {/* Approve */}
                          {(p.status === 'SUBMITTED_FOR_REVIEW' || (p.status as string) === 'PENDING' || p.status === 'REJECTED') && (
                            <button className="icon-action approve" onClick={() => handleApprove(p.id)} title="Approve"><Check size={15} /></button>
                          )}
                          {/* Reject */}
                          {(p.status === 'SUBMITTED_FOR_REVIEW' || (p.status as string) === 'PENDING' || p.status === 'APPROVED') && (
                            <button className="icon-action reject" onClick={() => setRejecting(rejecting === p.id ? null : p.id)} title="Reject"><X size={15} /></button>
                          )}
                          {/* Suspend / Activate */}
                          {p.status === 'APPROVED' && p.isActive && (
                            <button className="btn btn-secondary" style={{ padding: '2px 6px', fontSize: 11 }} onClick={() => handleSuspend(p.id)}>Suspend</button>
                          )}
                          {p.status === 'APPROVED' && !p.isActive && (
                            <button className="btn btn-secondary" style={{ padding: '2px 6px', fontSize: 11 }} onClick={() => handleActivate(p.id)}>Activate</button>
                          )}
                          {/* Hard Delete */}
                          <button className="icon-action reject" onClick={() => handleHardDelete(p.id)} title="Delete Permanently" style={{ background: '#fef2f2', border: '1px solid #fecaca', color: '#ef4444' }}><Trash2 size={15} /></button>
                          {/* Images */}
                          <button
                            className="icon-action"
                            onClick={() => setImagePanel(imagePanel === p.id ? null : p.id)}
                            title="View images"
                            style={{ background: '#eff6ff', color: '#3b82f6', border: '1px solid #bfdbfe' }}
                          ><Images size={15} /></button>
                          <button
                            className="icon-action"
                            onClick={() => setDetailsPanel(detailsPanel === p.id ? null : p.id)}
                            title="View product details"
                            aria-label="View product details"
                            style={{ background: '#f5f3ff', color: '#7c3aed', border: '1px solid #ddd6fe' }}
                          ><ChevronDown size={15} style={{ transform: detailsPanel === p.id ? 'rotate(180deg)' : 'none' }} /></button>
                        </div>
                      </td>
                    </tr>

                    {detailsPanel === p.id && (
                      <tr>
                        <td colSpan={7} style={{ background: 'var(--surface-2)', padding: '16px 20px' }}>
                          <strong>Product details</strong>
                          <p style={{ margin: '8px 0' }}>{p.description || 'No description provided.'}</p>
                          <small>Slug: {p.slug} · Category: {p.categoryName || '—'} · Active: {p.isActive ? 'Yes' : 'No'} · Created: {p.createdAt ? formatDate(p.createdAt) : '—'} · Updated: {p.updatedAt ? formatDate(p.updatedAt) : '—'}</small>
                          {p.rejectionReason && <p style={{ color: '#b91c1c', marginBottom: 0 }}>Review note: {p.rejectionReason}</p>}
                        </td>
                      </tr>
                    )}

                    {/* Reject reason inline */}
                    {rejecting === p.id && (
                      <tr key={`reject-${p.id}`}>
                        <td colSpan={7} style={{ background: '#fef2f2', padding: '12px 20px' }}>
                          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                            <input
                              value={rejectReason}
                              onChange={e => setRejectReason(e.target.value)}
                              placeholder="Rejection reason (optional)"
                              style={{ flex: 1, padding: '6px 10px', border: '1px solid #fca5a5', borderRadius: 6, fontSize: 13 }}
                            />
                            <button onClick={() => handleReject(p.id)} style={{ padding: '6px 14px', background: '#dc2626', color: '#fff', border: 'none', borderRadius: 6, fontSize: 13, cursor: 'pointer' }}>Reject</button>
                            <button onClick={() => setRejecting(null)} style={{ padding: '6px 14px', background: '#f3f4f6', border: 'none', borderRadius: 6, fontSize: 13, cursor: 'pointer' }}>Cancel</button>
                          </div>
                        </td>
                      </tr>
                    )}

                    {/* Image upload panel */}
                    {imagePanel === p.id && (
                      <tr key={`img-${p.id}`}>
                        <td colSpan={7} style={{ background: 'var(--surface-2)', padding: '16px 20px' }}>
                          <div style={{ maxWidth: 680 }}>
                            <h4 style={{ margin: '0 0 12px', fontSize: 14 }}>Approved Product Images — {p.name}</h4>

                            {/* Existing images */}
                            {p.images?.length > 0 ? (
                              <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginBottom: 16 }}>
                                {p.images.map((img, i) => (
                                  <div key={i} style={{ position: 'relative' }}>
                                    <img src={img.url} alt="" style={{ width: 80, height: 80, objectFit: 'cover', borderRadius: 6, border: '1px solid var(--line)' }} />
                                    {i === 0 && <span style={{ position: 'absolute', bottom: 2, left: 2, fontSize: 9, background: '#3b82f6', color: '#fff', padding: '1px 4px', borderRadius: 3 }}>Primary</span>}
                                  </div>
                                ))}
                              </div>
                            ) : (
                              <p style={{ fontSize: 13, color: '#6b7280' }}>No approved images found for this product.</p>
                            )}
                          </div>
                        </td>
                      </tr>
                    )}
                  </Fragment>
                ))}
              </tbody>
            </table>
          </div>
          {filtered.length === 0 && <div className="empty-state"><Clock size={22} /><p>No products in this category.</p></div>}
        </div>
      )}
    </div>
  );
}
