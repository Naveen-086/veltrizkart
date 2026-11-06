'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { TrendingUp, ShoppingCart, Users, Package, AlertTriangle, Clock } from 'lucide-react';
import { api } from '@/lib/api';
import type { DashboardStats } from '@/types';
import { formatPrice, formatDate, getStatusClass } from '@/lib/format';
import { LineChart, Line, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts';

export default function AdminDashboardPage() { 
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [requestVersion, setRequestVersion] = useState(0);

  useEffect(() => {
    setLoading(true);
    setError('');
    api.admin.dashboard()
      .then((res) => setStats(res.data))
      .catch((requestError: unknown) => {
        setError(requestError instanceof Error ? requestError.message : 'Could not load the dashboard.');
      })
      .finally(() => setLoading(false));
  }, [requestVersion]);

  if (loading) return <div className="admin-content"><div className="skeleton-card" style={{ height: 200 }} /></div>;
  if (!stats) return (
    <div className="admin-content empty-state">
      <p role="alert">{error || 'Could not load the dashboard.'}</p>
      <button className="primary-button" onClick={() => setRequestVersion((version) => version + 1)}>Try again</button>
    </div>
  );

  const cards = [
    { label: 'Total Revenue', value: formatPrice(stats.totalRevenue), icon: TrendingUp, color: 'green' },
    { label: 'Total Orders', value: stats.totalOrders, icon: ShoppingCart, color: 'blue' },
    { label: 'Total Customers', value: stats.totalCustomers, icon: Users, color: 'purple' },
    { label: 'Total Products', value: stats.totalProducts, icon: Package, color: 'orange' },
  ];

  return (
    <div className="admin-content admin-dashboard-page">
      <div className="admin-page-header"><div><h1>Dashboard</h1><p>Platform overview at a glance</p></div></div>
      <div className="stat-cards">
        {cards.map((card) => (
          <div key={card.label} className={`stat-card ${card.color}`}>
            <div className="stat-card-icon"><card.icon size={22} /></div>
            <div><span className="stat-card-label">{card.label}</span><strong className="stat-card-value">{card.value}</strong></div>
          </div>
        ))}
      </div>
      <div className="admin-grid">
        <div className="admin-card chart-card admin-dashboard-chart">
          <h3>Revenue trend</h3>
          <ResponsiveContainer width="100%" height={260}>
            <LineChart data={stats.revenueChart}>
              <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
              <XAxis dataKey="month" tick={{ fontSize: 11 }} stroke="#9ca3af" />
              <YAxis tick={{ fontSize: 11 }} stroke="#9ca3af" tickFormatter={(v) => `₹${v / 1000}k`} />
              <Tooltip formatter={(v: number) => formatPrice(v)} contentStyle={{ fontSize: 12, borderRadius: 8 }} />
              <Line type="monotone" dataKey="revenue" stroke="var(--fk-blue)" strokeWidth={2.5} dot={{ fill: '#60a5fa', r: 3 }} />
            </LineChart>
          </ResponsiveContainer>
        </div>
        <div className="admin-card">
          <div className="admin-card-header"><h3>Alerts</h3></div>
          <div className="alert-list">
            <div className="alert-item warning"><AlertTriangle size={18} /> <div><strong>{stats.lowStockProducts} low-stock products</strong><span>Review and restock soon</span></div></div>
            <div className="alert-item info"><Clock size={18} /> <div><strong>{stats.pendingApprovals} pending approvals</strong><span>Products awaiting review</span></div></div>
          </div>
          <Link href="/admin/products" className="text-link">Manage products</Link>
        </div>
      </div>
      <div className="admin-card">
        <div className="admin-card-header"><h3>Recent orders</h3><Link href="/admin/orders" className="text-link">View all</Link></div>
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead><tr><th>Order</th><th>Customer</th><th>Date</th><th>Status</th><th>Total</th></tr></thead>
            <tbody>
              {stats.recentOrders.map((order) => (
                <tr key={order.id}>
                  <td><strong>{order.orderNumber}</strong></td><td>{order.userName}</td><td>{formatDate(order.createdAt)}</td>
                  <td><span className={`status-badge ${getStatusClass(order.status)}`}>{order.status}</span></td>
                  <td>{formatPrice(order.total)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
