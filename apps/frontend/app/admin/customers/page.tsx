'use client';

import { useEffect, useState } from 'react';
import { api } from '@/lib/api';
import type { User } from '@/types';
import { formatDate } from '@/lib/format';

export default function AdminCustomersPage() {
  const [customers, setCustomers] = useState<User[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [requestVersion, setRequestVersion] = useState(0);

  useEffect(() => {
    setLoading(true);
    setError('');
    api.admin.getCustomers()
      .then((res) => setCustomers(res.data))
      .catch((requestError: unknown) => {
        setError(requestError instanceof Error ? requestError.message : 'Could not load customers.');
      })
      .finally(() => setLoading(false));
  }, [requestVersion]);

  return (
    <div className="admin-content">
      <div className="admin-page-header"><div><h1>Customers</h1><p>View all registered customers on the platform</p></div></div>
      {loading ? <div className="skeleton-card" style={{ height: 300 }} /> : error ? (
        <div className="empty-state">
          <p role="alert">{error}</p>
          <button className="primary-button" onClick={() => setRequestVersion((version) => version + 1)}>Try again</button>
        </div>
      ) : (
        <div className="admin-card">
          <div className="admin-table-wrap">
            <table className="admin-table">
              <thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>Joined</th></tr></thead>
              <tbody>
                {customers.map((c) => (
                  <tr key={c.id}><td><strong>{c.name}</strong></td><td>{c.email}</td><td>{c.phone ?? '—'}</td><td>{formatDate(c.createdAt)}</td></tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
