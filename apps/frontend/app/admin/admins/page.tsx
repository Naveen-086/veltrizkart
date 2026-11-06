'use client';

import { useEffect, useState } from 'react';
import { api } from '@/lib/api';
import type { User } from '@/types';
import { formatDate } from '@/lib/format';
import { Plus, Key, Trash2 } from 'lucide-react';
import { useAppSelector } from '@/store/hooks';
import { useAppFeedback } from '@/lib/app-feedback';

export default function AdminAdminsPage() {
  const [admins, setAdmins] = useState<User[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [showAddForm, setShowAddForm] = useState(false);
  const user = useAppSelector(s => s.app.auth.user);
  const feedback = useAppFeedback();
  const isSuperAdmin = user?.role === 'SUPER_ADMIN';
  
  const [formData, setFormData] = useState({
    firstName: '',
    lastName: '',
    email: '',
    password: '',
    phone: '',
  });
  const [adding, setAdding] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  const fetchAdmins = () => {
    setLoading(true);
    setLoadError('');
    api.admin.getAdmins().then((res) => { 
      setAdmins(res.data); 
      setLoading(false); 
    }).catch((err) => {
      setLoadError(err instanceof Error ? err.message : 'Could not load administrators.');
      setLoading(false);
    });
  };

  useEffect(() => { fetchAdmins(); }, []);

  const handleAddAdmin = async (e: React.FormEvent) => {
    e.preventDefault();
    setAdding(true);
    setErrorMsg('');
    try {
      await api.admin.createAdmin(formData);
      feedback.success('Administrator created');
      setShowAddForm(false);
      setFormData({ firstName: '', lastName: '', email: '', password: '', phone: '' });
      fetchAdmins();
    } catch (err: any) {
      const message = err.message || 'Failed to create admin';
      setErrorMsg(message);
      feedback.error('Could not create administrator', message);
    } finally {
      setAdding(false);
    }
  };

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div>
          <h1>Admins</h1>
          <p>Manage administrator accounts</p>
        </div>
        {isSuperAdmin && (
          <button className="btn btn-primary" onClick={() => setShowAddForm(!showAddForm)}>
            <Plus size={16} /> Add Admin
          </button>
        )}
      </div>

      {isSuperAdmin && showAddForm && (
        <div className="admin-card" style={{ marginBottom: 20 }}>
          <h3 style={{ margin: '0 0 16px' }}>Create New Administrator</h3>
          {errorMsg && <div style={{ color: 'red', marginBottom: 16 }}>{errorMsg}</div>}
          <form onSubmit={handleAddAdmin} style={{ display: 'grid', gap: '16px', gridTemplateColumns: '1fr 1fr' }}>
            <div>
              <label style={{ display: 'block', marginBottom: 4 }}>First Name</label>
              <input required value={formData.firstName} onChange={e => setFormData({...formData, firstName: e.target.value})} className="form-input" style={{ width: '100%' }} />
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: 4 }}>Last Name</label>
              <input value={formData.lastName} onChange={e => setFormData({...formData, lastName: e.target.value})} className="form-input" style={{ width: '100%' }} />
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: 4 }}>Email</label>
              <input required type="email" value={formData.email} onChange={e => setFormData({...formData, email: e.target.value})} className="form-input" style={{ width: '100%' }} />
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: 4 }}>Password</label>
              <input required type="password" value={formData.password} onChange={e => setFormData({...formData, password: e.target.value})} className="form-input" style={{ width: '100%' }} />
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: 4 }}>Phone</label>
              <input value={formData.phone} onChange={e => setFormData({...formData, phone: e.target.value})} className="form-input" style={{ width: '100%' }} />
            </div>
            <div style={{ gridColumn: '1 / -1', display: 'flex', gap: 10, marginTop: 8 }}>
              <button type="submit" className="btn btn-primary" disabled={adding}>
                {adding ? 'Creating...' : 'Create Admin'}
              </button>
              <button type="button" className="btn btn-secondary" onClick={() => setShowAddForm(false)}>
                Cancel
              </button>
            </div>
          </form>
        </div>
      )}

      {loading ? <div className="skeleton-card" style={{ height: 300 }} /> : loadError ? (
        <div className="empty-state">
          <p>{loadError}</p>
          <button className="primary-button" onClick={fetchAdmins}>Try again</button>
        </div>
      ) : (
        <div className="admin-card">
          <div className="admin-table-wrap">
            <table className="admin-table">
              <thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>Joined</th>{isSuperAdmin && <th>Actions</th>}</tr></thead>
              <tbody>
                {admins.map((c) => (
                  <tr key={c.id}>
                    <td><strong>{c.firstName} {c.lastName}</strong></td>
                    <td>{c.email}</td>
                    <td>{c.phone ?? '—'}</td>
                    <td>{formatDate(c.createdAt)}</td>
                    {isSuperAdmin && (
                      <td>
                        <div style={{ display: 'flex', gap: '8px' }}>
                          <button 
                            className="btn btn-secondary" 
                            style={{ padding: '4px 8px', fontSize: '0.8rem' }}
                            onClick={async () => {
                              const newPwd = await feedback.prompt(`Set a new password for ${c.email}.`, '', 'Reset password', 'New password');
                              if (newPwd) {
                                try {
                                  await api.admin.updateAdminPassword(c.id, newPwd);
                                  feedback.success('Password updated');
                                } catch(e:any) {
                                  feedback.error('Could not update password', e.message || 'Please try again.');
                                }
                              }
                            }}>
                            <Key size={14} style={{ marginRight: 4 }} /> Reset Pwd
                          </button>
                          
                          {user?.id !== c.id && (
                            <button 
                              className="btn icon-action reject" 
                              style={{ padding: '4px 8px', fontSize: '0.8rem', background: '#fef2f2', border: '1px solid #fecaca', color: '#ef4444' }}
                              onClick={async () => {
                                if (await feedback.confirm(`Delete administrator ${c.email}? This cannot be undone.`, 'Delete administrator')) {
                                  try {
                                    await api.admin.deleteAdmin(c.id);
                                    fetchAdmins();
                                    feedback.success('Administrator deleted');
                                  } catch(e:any) {
                                    feedback.error('Could not delete administrator', e.message || 'Please try again.');
                                  }
                                }
                              }}
                              title="Delete Admin">
                              <Trash2 size={14} /> Delete
                            </button>
                          )}
                        </div>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
            {admins.length === 0 && <div className="empty-state"><p>No admins found.</p></div>}
          </div>
        </div>
      )}
    </div>
  );
}
