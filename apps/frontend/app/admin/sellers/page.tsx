'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { Check, X, Clock, Store, Ban, ShieldCheck, UserPlus, Pencil } from 'lucide-react';
import { api } from '@/lib/api';
import type { AdminSeller, SellerApplication } from '@/types';
import { formatDate } from '@/lib/format';
import { useAppFeedback } from '@/lib/app-feedback';

export default function AdminSellersPage() {
  const feedback = useAppFeedback();
  const [applications, setApplications] = useState<SellerApplication[]>([]);
  const [sellers, setSellers] = useState<AdminSeller[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [activeTab, setActiveTab] = useState<'sellers' | 'applications'>('sellers');

  useEffect(() => { loadData(); }, []);

  const loadData = async () => {
    setLoading(true);
    setLoadError('');
    try {
      const [appRes, sellerRes] = await Promise.all([
        api.admin.getSellerApplications(),
        api.admin.getSellers()
      ]);
      setApplications(appRes.data);
      setSellers(sellerRes.data);
    } catch (e) {
      setLoadError(e instanceof Error ? e.message : 'Could not load sellers and applications.');
    } finally {
      setLoading(false);
    }
  };

  const handleApproveApp = async (id: string) => {
    try { await api.admin.approveSellerApplication(id); loadData(); feedback.success('Seller application approved'); }
    catch (error) { feedback.error('Could not approve application', error instanceof Error ? error.message : 'Please try again.'); }
  };
  const handleRejectApp = async (id: string) => {
    try { await api.admin.rejectSellerApplication(id); loadData(); feedback.success('Seller application rejected'); }
    catch (error) { feedback.error('Could not reject application', error instanceof Error ? error.message : 'Please try again.'); }
  };

  const handleStatusChange = async (userId: string, currentStatus: string) => {
    const newStatus = currentStatus === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    const action = newStatus === 'ACTIVE' ? 'activate' : 'suspend';
    if (await feedback.confirm(`${action === 'suspend' ? 'Suspend' : 'Activate'} this seller?`, `${action} seller`)) {
      try {
        await api.admin.updateSellerStatus(userId, newStatus);
        loadData();
        feedback.success(`Seller ${action}d`);
      } catch (error) {
        feedback.error(`Could not ${action} seller`, error instanceof Error ? error.message : 'Please try again.');
      }
    }
  };

  return (
    <div className="admin-content">
      <div className="admin-page-header"><div><h1>Sellers</h1><p>Manage sellers and review applications</p></div><Link href="/admin/sellers/onboard" className="primary-button"><UserPlus size={16} /> Onboard Seller</Link></div>
      
      <div className="filter-tabs admin-filter-tabs">
        <button className={activeTab === 'sellers' ? 'active' : ''} onClick={() => setActiveTab('sellers')}>Active Sellers</button>
        <button className={activeTab === 'applications' ? 'active' : ''} onClick={() => setActiveTab('applications')}>Applications {applications.filter(a => a.status === 'PENDING').length > 0 && `(${applications.filter(a => a.status === 'PENDING').length})`}</button>
      </div>

      {loading ? <div className="skeleton-card" style={{ height: 200 }} /> : loadError ? (
        <div className="empty-state">
          <p>{loadError}</p>
          <button className="primary-button" onClick={loadData}>Try again</button>
        </div>
      ) : (
        <div className="admin-card">
          <div className="admin-table-wrap">
            {activeTab === 'sellers' ? (
              <table className="admin-table">
                <thead><tr><th>Business</th><th>Email</th><th>Phone</th><th>City</th><th>Joined</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>
                  {sellers.map((s) => (
                    <tr key={s.id}>
                      <td>
                        <Link href={`/admin/sellers/${s.id}`} className="admin-product-cell" style={{ color: 'inherit', textDecoration: 'none' }}>
                          <div className="admin-seller-icon"><Store size={16} /></div>
                          <strong>{s.shopName}</strong>
                        </Link>
                      </td>
                      <td>{s.businessEmail}</td><td>{s.phone}</td><td>{s.city}</td><td>{formatDate(s.createdAt)}</td>
                      <td><span className={`status-badge ${s.status === 'ACTIVE' ? 'bg-blue-100 text-blue-700' : 'bg-red-100 text-red-700'}`}>{s.status}</span></td>
                      <td>
                        <Link href={`/admin/sellers/${s.id}`} className="icon-action" title="View and manage seller" style={{ color: 'var(--fk-blue)' }}>
                          <Pencil size={16} />
                        </Link>
                        <button className="icon-action" style={{ color: s.status === 'ACTIVE' ? '#dc2626' : 'var(--fk-blue)' }} onClick={() => handleStatusChange(String(s.userId), s.status)} title={s.status === 'ACTIVE' ? 'Suspend' : 'Activate'}>
                          {s.status === 'ACTIVE' ? <Ban size={16} /> : <ShieldCheck size={16} />}
                        </button>
                      </td>
                    </tr>
                  ))}
                  {sellers.length === 0 && <tr><td colSpan={7}><div className="empty-state"><Clock size={22} /><p>No active sellers.</p></div></td></tr>}
                </tbody>
              </table>
            ) : (
              <table className="admin-table">
                <thead><tr><th>Business</th><th>Email</th><th>Applied</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>
                  {applications.map((app) => (
                    <tr key={app.id}>
                      <td><div className="admin-product-cell"><div className="admin-seller-icon"><Store size={16} /></div><strong>{app.businessName}</strong></div></td>
                      <td>{app.businessEmail}</td><td>{formatDate(app.createdAt)}</td>
                      <td><span className={`status-badge ${app.status === 'APPROVED' ? 'bg-blue-100 text-blue-700' : app.status === 'PENDING' ? 'bg-amber-100 text-amber-700' : 'bg-red-100 text-red-700'}`}>{app.status}</span></td>
                      <td>
                        <div className="admin-row-actions">
                          {app.status === 'PENDING' ? (
                            <>
                              <button className="icon-action approve" onClick={() => handleApproveApp(app.id)} title="Approve"><Check size={16} /></button>
                              <button className="icon-action reject" onClick={() => handleRejectApp(app.id)} title="Reject"><X size={16} /></button>
                            </>
                          ) : <span className="muted">—</span>}
                        </div>
                      </td>
                    </tr>
                  ))}
                  {applications.length === 0 && <tr><td colSpan={5}><div className="empty-state"><Clock size={22} /><p>No seller applications.</p></div></td></tr>}
                </tbody>
              </table>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
