'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { TrendingUp, ShoppingCart, DollarSign, ArrowRight, Activity, CreditCard, Clock } from 'lucide-react';
import { api } from '@/lib/api';
import { formatPrice, formatDate } from '@/lib/format';

export default function SellerDashboardPage() {
  const [stats, setStats] = useState<any | null>(null);
  const [settlements, setSettlements] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => { 
    Promise.all([
      api.seller.dashboard(),
      api.seller.getSettlements()
    ]).then(([dashboardRes, settlementsRes]) => {
      setStats(dashboardRes.data);
      setSettlements(settlementsRes.data);
    }).catch((requestError: unknown) => {
      setError(requestError instanceof Error ? requestError.message : 'Could not load seller dashboard.');
    }).finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="admin-content"><div className="skeleton-card" style={{ height: 200 }} /></div>;
  if (!stats) return <div className="admin-content"><p role="alert">{error || 'Failed to load dashboard.'}</p></div>;

  const earnings = stats.earnings || {};

  return (
    <div className="admin-content seller-dashboard-page">
      <div className="admin-page-header">
        <div><h1>Seller Dashboard</h1><p>Your business and earnings overview</p></div>
        <Link href="/seller/products" className="primary-button">Manage products <ArrowRight size={16} /></Link>
      </div>

      <div className="stat-cards seller-dashboard-stats">
        <div className="stat-card blue">
          <div className="stat-card-icon"><TrendingUp size={22} /></div>
          <div><span className="stat-card-label">Gross Revenue</span><strong className="stat-card-value">{formatPrice(earnings.gross)}</strong></div>
        </div>
        <div className="stat-card orange">
          <div className="stat-card-icon"><ShoppingCart size={22} /></div>
          <div><span className="stat-card-label">Paid Orders</span><strong className="stat-card-value">{stats.totalOrders}</strong></div>
        </div>
        <div className="stat-card orange">
          <div className="stat-card-icon"><Activity size={22} /></div>
          <div><span className="stat-card-label">Platform Fee</span><strong className="stat-card-value">{formatPrice(earnings.commission)}</strong></div>
        </div>
        <div className="stat-card green">
          <div className="stat-card-icon"><DollarSign size={22} /></div>
          <div><span className="stat-card-label">Net Earnings</span><strong className="stat-card-value">{formatPrice(earnings.net)}</strong></div>
        </div>
        <div className="stat-card purple">
          <div className="stat-card-icon"><CreditCard size={22} /></div>
          <div>
            <span className="stat-card-label">Settled / Pending</span>
            <strong className="stat-card-value" style={{ fontSize: '20px' }}>
              <span style={{ color: 'var(--fk-blue)' }}>{formatPrice(earnings.settled)}</span> / <span style={{ color: '#d97706' }}>{formatPrice(earnings.pending)}</span>
            </strong>
          </div>
        </div>
      </div>
      <p className="muted" style={{ marginTop: -12, marginBottom: 24 }}>
        Revenue includes successful payments for orders in progress. Payouts become eligible after delivery.
      </p>

      <div className="admin-grid">
        <div className="admin-card">
          <div className="admin-card-header"><h3>Recent Settlements</h3></div>
          <div className="admin-table-wrap">
            <table className="admin-table">
              <thead><tr><th>Date</th><th>Order</th><th>Amount</th><th>Status</th><th>Note</th></tr></thead>
              <tbody>
                {settlements.map((s) => (
                  <tr key={s.id}>
                    <td>{formatDate(s.settledAt)}</td>
                    <td>{s.orderId ? `#${s.orderId}` : '-'}</td>
                    <td><strong style={{ color: 'var(--fk-blue)' }}>{formatPrice(s.netAmount)}</strong></td>
                    <td>
                      <span className={`status-badge ${s.payoutStatus === 'SUCCESS' ? 'bg-blue-100 text-blue-700' : s.payoutStatus === 'FAILED' ? 'bg-red-100 text-red-700' : 'bg-yellow-100 text-yellow-700'}`}>
                        {s.payoutStatus === 'SUCCESS' ? 'PAID' : s.payoutStatus}
                      </span>
                      {s.failureReason && <div style={{ color: '#b91c1c', fontSize: 12, marginTop: 4 }}>{s.failureReason}</div>}
                    </td>
                    <td style={{ fontSize: '13px', color: '#6b7280' }}>{s.note}</td>
                  </tr>
                ))}
                {settlements.length === 0 && (
                  <tr><td colSpan={5}><div className="empty-state"><Clock size={22} /><p>No payouts yet.</p></div></td></tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
