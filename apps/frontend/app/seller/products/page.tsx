'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { Plus, Package, EyeOff, Eye, Trash2, RotateCcw, UploadCloud, X, Pencil } from 'lucide-react';
import { api } from '@/lib/api';
import type { Product, Category } from '@/types';
import { formatPrice, formatDate } from '@/lib/format';
import { useAppFeedback } from '@/lib/app-feedback';

const STATUS_LABELS: Record<string, { label: string; cls: string }> = {
  SUBMITTED_FOR_REVIEW: { label: 'Pending Review', cls: 'bg-amber-100 text-amber-700' },
  APPROVED:             { label: 'Approved',        cls: 'bg-blue-100 text-blue-700' },
  REJECTED:             { label: 'Rejected',        cls: 'bg-red-100 text-red-700' },
};

function slugify(s: string) {
  return s.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/(^-|-$)/g, '');
}

export default function SellerProductsPage() {
  const feedback = useAppFeedback();
  const [products, setProducts] = useState<Product[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [categoryLoadError, setCategoryLoadError] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState({ name: '', description: '', price: '', stock: '', sku: '', categoryId: '', slug: '' });
  const [selectedImages, setSelectedImages] = useState<File[]>([]);
  const [imagePreviews, setImagePreviews] = useState<{ file: File; url: string }[]>([]);
  const [isDraggingImages, setIsDraggingImages] = useState(false);
  const [pendingImageProductId, setPendingImageProductId] = useState<string | null>(null);
  const [editingProductId, setEditingProductId] = useState<string | null>(null);
  const [existingImages, setExistingImages] = useState<any[]>([]);
  const [saving, setSaving] = useState(false);
  const [actionId, setActionId] = useState<string | null>(null);
  const imageInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    const previews = selectedImages.map(file => ({ file, url: URL.createObjectURL(file) }));
    setImagePreviews(previews);
    return () => previews.forEach(preview => URL.revokeObjectURL(preview.url));
  }, [selectedImages]);

  const loadProducts = useCallback(async () => {
    setLoading(true);
    setLoadError('');
    try {
      const res = await api.products.getBySeller('me');
      setProducts(res.data);
    } catch (err) {
      setLoadError(err instanceof Error ? err.message : 'Could not load your products.');
    }
    finally { setLoading(false); }
  }, []);

  const loadCategories = useCallback(async () => {
    setCategoryLoadError('');
    try {
      const response = await api.categories.list();
      setCategories(response.data);
    } catch (error) {
      setCategoryLoadError(error instanceof Error ? error.message : 'Could not load marketplace categories.');
    }
  }, []);

  useEffect(() => {
    void loadProducts();
    void loadCategories();
  }, [loadCategories, loadProducts]);

  const handleCreate = async () => {
    if (!pendingImageProductId && !form.categoryId) { feedback.error('Select a category before creating the product.'); return; }
    setSaving(true);
    try {
      let productId = pendingImageProductId;
      if (editingProductId && !productId) {
        const res = await api.products.update(editingProductId, {
          name: form.name,
          description: form.description,
          price: Number(form.price),
          categoryId: Number(form.categoryId),
          quantity: Number(form.stock) || 0,
          slug: form.slug || slugify(form.name),
        } as any);
        productId = res.data.id;
      } else if (!productId) {
        const res = await api.products.create({
          name: form.name,
          description: form.description,
          price: Number(form.price),
          sku: form.sku,
          categoryId: Number(form.categoryId),
          quantity: Number(form.stock) || 0,
          slug: form.slug || slugify(form.name),
        } as any);
        productId = res.data.id;
      }

      if (selectedImages.length) {
        const uploadProductId = productId;
        if (!uploadProductId) throw new Error('Product was not created');
        setPendingImageProductId(uploadProductId);
        const uploads = await Promise.allSettled(
          selectedImages.map(file => api.seller.uploadProductImage(uploadProductId, file)),
        );
        const failedImages = uploads.flatMap((result, index) => result.status === 'rejected' ? [selectedImages[index]] : []);
        if (failedImages.length) {
          setSelectedImages(failedImages);
          setForm({ name: '', description: '', price: '', stock: '', sku: '', categoryId: '', slug: '' });
          await loadProducts();
          feedback.error('Product created, but some photos could not be uploaded', `${failedImages.length} photo(s) remain. Retry to upload them.`);
          return;
        }
      }

      await loadProducts();
      feedback.success(pendingImageProductId ? 'Product photos uploaded' : editingProductId ? 'Product changes submitted for review' : 'Product submitted for review');
      setPendingImageProductId(null);
      setEditingProductId(null);
      setSelectedImages([]);
      setExistingImages([]);
      setShowForm(false);
      setForm({ name: '', description: '', price: '', stock: '', sku: '', categoryId: '', slug: '' });
    } catch (err) {
      feedback.error(
        pendingImageProductId ? 'Could not upload photos' : editingProductId ? 'Could not update product' : 'Could not create product',
        err instanceof Error ? err.message : 'Please try again.',
      );
    } finally { setSaving(false); }
  };

  const addImages = (files: FileList | File[]) => {
    const allowedTypes = ['image/jpeg', 'image/png', 'image/webp'];
    const incoming = Array.from(files);
    const valid = incoming.filter(file => allowedTypes.includes(file.type) && file.size <= 5 * 1024 * 1024);
    if (valid.length !== incoming.length) {
      feedback.error('Some photos were not added', 'Choose JPEG, PNG, or WebP images up to 5 MB each.');
    }
    if (valid.length) setSelectedImages(current => [...current, ...valid]);
  };

  const handleSuspend = async (id: string) => {
    setActionId(id);
    try {
      await api.products.suspend(id);
      setProducts(ps => ps.map(p => p.id === id ? { ...p, isActive: false } : p));
      feedback.success('Product hidden from customers');
    } catch (err: any) { feedback.error('Could not suspend product', err.message || 'Please try again.'); }
    finally { setActionId(null); }
  };

  const handleActivate = async (id: string) => {
    setActionId(id);
    try {
      await api.products.activate(id);
      setProducts(ps => ps.map(p => p.id === id ? { ...p, isActive: true } : p));
      feedback.success('Product visible to customers');
    } catch (err: any) { feedback.error('Could not activate product', err.message || 'Please try again.'); }
    finally { setActionId(null); }
  };

  const handleDelete = async (id: string, name: string) => {
    if (!await feedback.confirm(`Delete "${name}"? This cannot be undone.`, 'Delete product')) return;
    setActionId(id);
    try {
      await api.products.deleteProduct(id);
      setProducts(ps => ps.filter(p => p.id !== id));
      feedback.success('Product deleted');
    } catch (err: any) { feedback.error('Could not delete product', err.message || 'Please try again.'); }
    finally { setActionId(null); }
  };

  const handleEdit = (product: Product) => {
    setEditingProductId(product.id);
    setPendingImageProductId(null);
    setSelectedImages([]);
    setExistingImages([]);
    void api.seller.getProductImages(product.id).then(response => setExistingImages(response.data)).catch(() => setExistingImages([]));
    setForm({
      name: product.name ?? '',
      description: product.description ?? '',
      price: String(product.price ?? ''),
      stock: String(product.stock ?? ''),
      sku: product.sku ?? '',
      categoryId: String(product.categoryId ?? ''),
      slug: product.slug ?? slugify(product.name ?? ''),
    });
    setShowForm(true);
  };

  const resetForm = () => {
    setShowForm(false);
    setEditingProductId(null);
    setPendingImageProductId(null);
    setSelectedImages([]);
    setExistingImages([]);
    setForm({ name: '', description: '', price: '', stock: '', sku: '', categoryId: '', slug: '' });
  };

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div><h1>My Products</h1><p>Manage your product listings</p></div>
        <button className="primary-button" onClick={() => { if (showForm) resetForm(); else { resetForm(); setShowForm(true); } }}><Plus size={16} /> Add product</button>
      </div>
      {categoryLoadError && <div className="auth-error" role="alert">{categoryLoadError} <button onClick={() => void loadCategories()}>Retry</button></div>}

      {showForm && (
        <div className="admin-card" style={{ marginBottom: 24 }}>
          <h3>{pendingImageProductId ? 'Finish uploading product photos' : editingProductId ? 'Edit product' : 'New product'}</h3>
          {pendingImageProductId && <p style={{ color: '#6b7280' }}>The product was created. Retry uploads to attach the remaining photos.</p>}
          <div className="form-grid">
            <div className="form-field">
              <label>Product name *</label>
              <input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value, slug: slugify(e.target.value) })} placeholder="e.g. Wooden Wall Clock" />
            </div>
            <div className="form-field">
              <label>SKU</label>
              <input value={form.sku} onChange={(e) => setForm({ ...form, sku: e.target.value })} placeholder="e.g. WC-001" />
            </div>
            <div className="form-field">
              <label>Price (₹) *</label>
              <input type="number" min="0" value={form.price} onChange={(e) => setForm({ ...form, price: e.target.value })} />
            </div>
            <div className="form-field">
              <label>Stock quantity</label>
              <input type="number" min="0" value={form.stock} onChange={(e) => setForm({ ...form, stock: e.target.value })} />
            </div>
            <div className="form-field">
              <label>Category *</label>
              <select value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })}>
                <option value="">— Select category —</option>
                {categories.map(c => <option key={c.id} value={String(c.id)}>{c.name}</option>)}
              </select>
            </div>
            <div className="form-field">
              <label>URL slug</label>
              <input value={form.slug} onChange={(e) => setForm({ ...form, slug: e.target.value })} placeholder="auto-generated from name" />
            </div>
            <div className="form-field full">
              <label>Description</label>
              <textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} rows={3} />
            </div>
            <div className="form-field full">
              <label>Product photos</label>
              {editingProductId && existingImages.length > 0 && (
                <div style={{ display: 'grid', gap: 8, marginBottom: 12 }}>
                  {existingImages.map(image => {
                    const status = String(image.status ?? 'UNDER_REVIEW');
                    const statusLabel = status === 'VERIFIED' ? 'Approved'
                      : status === 'REJECTED' ? 'Rejected'
                      : 'Waiting for Admin Approval';
                    const statusColor = status === 'VERIFIED' ? '#166534'
                      : status === 'REJECTED' ? '#b91c1c'
                      : '#b45309';
                    return (
                      <div key={image.id} style={{ display: 'flex', alignItems: 'center', gap: 10, padding: 8, border: '1px solid #e5e7eb', borderRadius: 6 }}>
                        {/* eslint-disable-next-line @next/next/no-img-element */}
                        <img src={image.marketplaceUrl || image.originalUrl} alt="" style={{ width: 48, height: 48, objectFit: 'cover', borderRadius: 4 }} />
                        <div><strong style={{ color: statusColor, fontSize: 13 }}>{statusLabel}</strong>{image.rejectionReason && <div style={{ color: '#6b7280', fontSize: 12 }}>{image.rejectionReason}</div>}</div>
                      </div>
                    );
                  })}
                </div>
              )}
              <input
                ref={imageInputRef}
                type="file"
                accept="image/jpeg,image/png,image/webp"
                multiple
                hidden
                onChange={event => {
                  if (event.target.files) addImages(event.target.files);
                  event.target.value = '';
                }}
              />
              <button
                type="button"
                onClick={() => imageInputRef.current?.click()}
                onDragOver={event => { event.preventDefault(); setIsDraggingImages(true); }}
                onDragLeave={() => setIsDraggingImages(false)}
                onDrop={event => {
                  event.preventDefault();
                  setIsDraggingImages(false);
                  addImages(event.dataTransfer.files);
                }}
                style={{
                  width: '100%', padding: '24px', border: `2px dashed ${isDraggingImages ? 'var(--fk-blue)' : '#cbd5e1'}`,
                  borderRadius: 8, background: isDraggingImages ? 'var(--fk-blue-light)' : '#f8fafc',
                  color: '#475569', cursor: 'pointer', display: 'flex', flexDirection: 'column',
                  alignItems: 'center', gap: 8,
                }}
              >
                <UploadCloud size={26} />
                <strong>Browse photos or drag and drop them here</strong>
                <span>JPEG, PNG, or WebP · Up to 5 MB each · Multiple photos supported</span>
              </button>
              {imagePreviews.length > 0 && (
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 12, marginTop: 12 }}>
                  {imagePreviews.map(({ file, url }, index) => (
                    <div key={`${file.name}-${index}`} style={{ position: 'relative' }}>
                      <img src={url} alt={file.name} style={{ width: 88, height: 88, objectFit: 'cover', borderRadius: 6, border: '1px solid #e5e7eb' }} />
                      <button type="button" onClick={() => setSelectedImages(current => current.filter((_, i) => i !== index))} aria-label={`Remove ${file.name}`} style={{ position: 'absolute', top: 3, right: 3, border: 0, borderRadius: '50%', width: 22, height: 22, cursor: 'pointer', background: '#fff', color: '#dc2626' }}>
                        <X size={14} />
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
          <div className="form-actions">
            <button className="primary-button" onClick={handleCreate} disabled={saving || (!pendingImageProductId && (!form.name || !form.price))}>
              {saving ? 'Saving...' : pendingImageProductId ? 'Retry photo upload' : editingProductId ? 'Save changes' : 'Create product'}
            </button>
            <button className="ghost-button" onClick={resetForm}>Cancel</button>
          </div>
          <p style={{ fontSize: 12, color: '#6b7280', marginTop: 12 }}>
            * Product will be submitted for admin review before appearing in the store.
          </p>
        </div>
      )}

      {loading ? <div className="skeleton-card" style={{ height: 200 }} /> : loadError ? (
        <div className="empty-state">
          <p role="alert">{loadError}</p>
          <button className="primary-button" onClick={() => void loadProducts()}>Try again</button>
        </div>
      ) : (
        <div className="admin-card">
          <div className="admin-table-wrap">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Product</th><th>Category</th><th>Price</th><th>Stock</th>
                  <th>Status</th><th>Visibility</th><th>Created</th><th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {products.map((p) => {
                  const statusInfo = STATUS_LABELS[p.status] ?? { label: p.status, cls: 'bg-gray-100 text-gray-700' };
                  const isBusy = actionId === p.id;
                  return (
                    <tr key={p.id} style={{ opacity: !p.isActive ? 0.6 : 1 }}>
                      <td>
                        <div className="admin-product-cell">
                          {p.images?.[0] && <img src={p.images[0].url} alt="" />}
                          <div><strong>{p.name}</strong><span>{p.sku}</span></div>
                        </div>
                      </td>
                      <td style={{ fontSize: 13 }}>{p.categoryName || '—'}</td>
                      <td>{formatPrice(p.price)}</td>
                      <td>{p.stock}</td>
                      <td><span className={`status-badge ${statusInfo.cls}`}>{statusInfo.label}</span></td>
                      <td>
                        <span className={`status-badge ${p.isActive ? 'bg-blue-100 text-blue-700' : 'bg-gray-100 text-gray-500'}`}>
                          {p.isActive ? 'Visible' : 'Hidden'}
                        </span>
                      </td>
                      <td>{formatDate(p.createdAt)}</td>
                      <td>
                        <div className="admin-row-actions">
                          <button
                            className="icon-action"
                            title="Edit product"
                            disabled={isBusy}
                            onClick={() => handleEdit(p)}
                            style={{ background: '#eff6ff', color: '#2563eb', border: '1px solid #bfdbfe', borderRadius: 6, padding: '4px 8px' }}
                          ><Pencil size={14} /></button>
                          {p.isActive && p.status === 'APPROVED' && (
                            <button
                              className="icon-action reject"
                              title="Suspend (hide from customers)"
                              disabled={isBusy}
                              onClick={() => handleSuspend(p.id)}
                            ><EyeOff size={15} /></button>
                          )}
                          {!p.isActive && p.status === 'APPROVED' && (
                            <button
                              className="icon-action approve"
                              title="Activate (show to customers)"
                              disabled={isBusy}
                              onClick={() => handleActivate(p.id)}
                            ><Eye size={15} /></button>
                          )}
                          {p.status === 'REJECTED' && (
                            <button
                              className="icon-action"
                              title="Resubmit for review"
                              disabled={isBusy}
                              onClick={async () => {
                                // Resubmit by updating with same data
                                try {
                                  setActionId(p.id);
                                  await api.products.update(p.id, { name: p.name, description: p.description, price: p.price, categoryId: p.categoryId, stock: p.stock, slug: p.slug } as any);
                                  await loadProducts();
                                  feedback.success('Product resubmitted for review');
                                } catch(e: any) { feedback.error('Could not resubmit product', e.message || 'Please try again.'); }
                                finally { setActionId(null); }
                              }}
                              style={{ background: '#eff6ff', color: '#3b82f6', border: '1px solid #bfdbfe', borderRadius: 6, padding: '4px 8px', cursor: 'pointer' }}
                            ><RotateCcw size={14} /></button>
                          )}
                          <button
                            className="icon-action reject"
                            title="Delete product"
                            disabled={isBusy}
                            onClick={() => handleDelete(p.id, p.name)}
                            style={{ background: '#fef2f2', color: '#dc2626' }}
                          ><Trash2 size={14} /></button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          {products.length === 0 && <div className="empty-state"><Package size={22} /><p>No products yet. Add your first listing.</p></div>}
        </div>
      )}
    </div>
  );
}
