'use client';

import { useEffect, useState } from 'react';
import { api } from '@/lib/api';
import type { Category } from '@/types';
import { Edit2, Plus, Trash2 } from 'lucide-react';
import { useAppFeedback } from '@/lib/app-feedback';
import { CATEGORY_ICON_OPTIONS, CategoryIcon } from '@/components/category-icon';

export default function AdminCategoriesPage() {
  const feedback = useAppFeedback();
  const [categories, setCategories] = useState<Category[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [showAddForm, setShowAddForm] = useState(false);
  const [editingCategoryId, setEditingCategoryId] = useState<string | null>(null);
  
  const [formData, setFormData] = useState({
    name: '',
    slug: '',
    description: '',
    icon: 'Store',
  });
  const [adding, setAdding] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  const fetchCategories = () => {
    setLoading(true);
    setLoadError('');
    api.categories.listAll().then((res) => {
      setCategories(res.data);
    }).catch((err) => {
      console.error(err);
      setLoadError(err instanceof Error ? err.message : 'Could not load categories.');
    }).finally(() => setLoading(false));
  };

  useEffect(() => { fetchCategories(); }, []);

  const slugify = (value: string) =>
    value.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/(^-|-$)+/g, '');

  const openCreateForm = () => {
    setEditingCategoryId(null);
    setFormData({ name: '', slug: '', description: '', icon: 'Store' });
    setErrorMsg('');
    setShowAddForm(!showAddForm);
  };

  const openEditForm = (category: Category) => {
    setEditingCategoryId(String(category.id));
    setFormData({
      name: category.name,
      slug: category.slug,
      description: category.description ?? '',
      icon: category.icon ?? 'Store',
    });
    setErrorMsg('');
    setShowAddForm(true);
  };

  const handleAddCategory = async (e: React.FormEvent) => {
    e.preventDefault();
    setAdding(true);
    setErrorMsg('');
    try {
      if (editingCategoryId) {
        await api.categories.update(editingCategoryId, formData);
        feedback.success('Category updated');
      } else {
        await api.categories.create(formData);
        feedback.success('Category created');
      }
      setShowAddForm(false);
      setEditingCategoryId(null);
      setFormData({ name: '', slug: '', description: '', icon: 'Store' });
      fetchCategories();
    } catch (err: any) {
      const message = err.message || 'Failed to create category';
      setErrorMsg(message);
      feedback.error('Could not create category', message);
    } finally {
      setAdding(false);
    }
  };

  const handleSuspend = async (id: string) => {
    try {
      await api.categories.remove(id); // Deactivates in backend
      fetchCategories();
      feedback.success('Category deactivated');
    } catch (e) {
      console.error(e);
      feedback.error('Could not deactivate category', e instanceof Error ? e.message : 'Please try again.');
    }
  };

  const handleActivate = async (id: string) => {
    try {
      await api.categories.activate(id);
      fetchCategories();
      feedback.success('Category activated');
    } catch (e) {
      console.error(e);
      feedback.error('Could not activate category', e instanceof Error ? e.message : 'Please try again.');
    }
  };

  const handleHardDelete = async (id: string) => {
    if (await feedback.confirm('Permanently delete this category? This cannot be undone.', 'Delete category')) {
      try {
        await api.categories.hardDelete(id);
        fetchCategories();
        feedback.success('Category deleted');
      } catch (e) {
        console.error(e);
        feedback.error('Could not delete category', e instanceof Error ? e.message : 'Please try again.');
      }
    }
  };

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div>
          <h1>Categories</h1>
          <p>Manage product categories</p>
        </div>
        <button className="btn btn-primary" onClick={() => setShowAddForm(!showAddForm)}>
          <Plus size={16} /> Add Category
        </button>
      </div>

      {showAddForm && (
        <div className="admin-card" style={{ marginBottom: 20 }}>
          <h3 style={{ margin: '0 0 16px' }}>{editingCategoryId ? 'Edit Category' : 'Create New Category'}</h3>
          {errorMsg && <div style={{ color: 'red', marginBottom: 16 }}>{errorMsg}</div>}
          <form onSubmit={handleAddCategory} style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
            <div>
              <label style={{ display: 'block', marginBottom: 4 }}>Category Name</label>
              <input
                required
                value={formData.name}
                onChange={e => setFormData({ ...formData, name: e.target.value, slug: slugify(e.target.value) })}
                className="form-input"
                style={{ width: '100%', maxWidth: '400px' }}
              />
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: 4 }}>Slug</label>
              <input
                required
                value={formData.slug}
                onChange={e => setFormData({ ...formData, slug: slugify(e.target.value) })}
                className="form-input"
                style={{ width: '100%', maxWidth: '400px' }}
              />
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: 4 }}>Description</label>
              <textarea value={formData.description} onChange={e => setFormData({...formData, description: e.target.value})} className="form-input" style={{ width: '100%', maxWidth: '400px', height: '100px' }} />
            </div>
            <fieldset style={{ border: 0, padding: 0, margin: 0 }}>
              <legend style={{ marginBottom: 8, fontWeight: 600 }}>Choose a category icon</legend>
              <div style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fill, minmax(88px, 1fr))',
                gap: 8,
                maxWidth: 720,
              }}>
                {CATEGORY_ICON_OPTIONS.map(({ name, label, icon: Icon }) => {
                  const selected = formData.icon === name;
                  return (
                    <button
                      key={name}
                      type="button"
                      aria-label={`${label} icon`}
                      aria-pressed={selected}
                      onClick={() => setFormData({ ...formData, icon: name })}
                      style={{
                        display: 'flex',
                        minHeight: 72,
                        flexDirection: 'column',
                        alignItems: 'center',
                        justifyContent: 'center',
                        gap: 5,
                        border: selected ? '2px solid var(--fk-blue)' : '1px solid #d1d5db',
                        borderRadius: 8,
                        background: selected ? 'var(--fk-blue-light)' : '#fff',
                        color: selected ? 'var(--fk-blue)' : '#475569',
                        cursor: 'pointer',
                      }}
                    >
                      <Icon size={21} aria-hidden="true" />
                      <span style={{ fontSize: 11 }}>{label}</span>
                    </button>
                  );
                })}
              </div>
            </fieldset>
            <div style={{ display: 'flex', gap: 10, marginTop: 8 }}>
              <button type="submit" className="btn btn-primary" disabled={adding}>
                {adding ? (editingCategoryId ? 'Saving...' : 'Creating...') : (editingCategoryId ? 'Save Category' : 'Create Category')}
              </button>
              <button type="button" className="btn btn-secondary" onClick={() => { setShowAddForm(false); setEditingCategoryId(null); }}>
                Cancel
              </button>
            </div>
          </form>
        </div>
      )}

      {loading ? <div className="skeleton-card" style={{ height: 300 }} /> : (
        <div className="admin-card">
          <div className="admin-table-wrap">
            <table className="admin-table">
              <thead><tr><th>ID</th><th>Icon</th><th>Name</th><th>Slug</th><th>Description</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {categories.map((c) => (
                  <tr key={c.id}>
                    <td>{c.id}</td>
                    <td><CategoryIcon name={c.icon} size={20} /></td>
                    <td><strong>{c.name}</strong></td>
                    <td>{c.slug}</td>
                    <td>{c.description || '—'}</td>
                    <td>
                      <span className={`status-badge ${c.active ? 'bg-blue-100 text-blue-700' : 'bg-red-100 text-red-700'}`}>
                        {c.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td>
                      <div className="admin-row-actions">
                        <button className="btn btn-secondary" style={{ padding: '2px 6px', fontSize: 11 }} onClick={() => openEditForm(c)}>
                          <Edit2 size={13} style={{ verticalAlign: 'middle', marginRight: 3 }} />Edit
                        </button>
                        {c.active && (
                          <button className="btn btn-secondary" style={{ padding: '2px 6px', fontSize: 11 }} onClick={() => handleSuspend(String(c.id))}>Suspend</button>
                        )}
                        {!c.active && (
                          <button className="btn btn-secondary" style={{ padding: '2px 6px', fontSize: 11 }} onClick={() => handleActivate(String(c.id))}>Activate</button>
                        )}
                        <button className="icon-action reject" onClick={() => handleHardDelete(String(c.id))} title="Delete Permanently" style={{ background: '#fef2f2', border: '1px solid #fecaca', color: '#ef4444' }}>
                          <Trash2 size={15} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {loadError && <div className="empty-state"><p>{loadError}</p></div>}
            {!loadError && categories.length === 0 && <div className="empty-state"><p>No categories found.</p></div>}
          </div>
        </div>
      )}
    </div>
  );
}
