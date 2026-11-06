'use client';

import { useEffect, useState } from 'react';
import { api } from '@/lib/api';

export default function AdminSettingsPage() {
  const [commissionRate, setCommissionRate] = useState('');
  const [lowStockThreshold, setLowStockThreshold] = useState('5');
  const [loading, setLoading] = useState(true);
  const [savingCommission, setSavingCommission] = useState(false);
  const [savingInventory, setSavingInventory] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const loadRate = async () => {
    setLoading(true);
    setError('');
    try {
      const [commission, inventory] = await Promise.all([
        api.admin.getCommissionRate(),
        api.admin.getLowStockThreshold(),
      ]);
      setCommissionRate(String(commission.data));
      setLowStockThreshold(String(inventory.data));
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not load commission rate.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadRate();
  }, []);

  const saveRate = async (event: React.FormEvent) => {
    event.preventDefault();
    const rate = Number(commissionRate);
    if (!Number.isFinite(rate) || rate < 0 || rate > 100) {
      setError('Enter a commission rate from 0 to 100.');
      return;
    }
    setSavingCommission(true);
    setError('');
    setMessage('');
    try {
      const response = await api.admin.updateCommissionRate(rate);
      setCommissionRate(String(response.data));
      setMessage('Commission rate updated. It will apply to new orders; existing order rates remain unchanged.');
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not update commission rate.');
    } finally {
      setSavingCommission(false);
    }
  };

  const saveInventoryThreshold = async (event: React.FormEvent) => {
    event.preventDefault();
    const threshold = Number(lowStockThreshold);
    if (!Number.isInteger(threshold) || threshold < 1 || threshold > 10000) {
      setError('Enter a whole-number stock threshold from 1 to 10000.');
      return;
    }
    setSavingInventory(true);
    setError('');
    setMessage('');
    try {
      const response = await api.admin.updateLowStockThreshold(threshold);
      setLowStockThreshold(String(response.data));
      setMessage('Low-stock alert threshold updated and applied to the product inventory view.');
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not update inventory settings.');
    } finally {
      setSavingInventory(false);
    }
  };

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div><h1>Platform Settings</h1><p>Manage marketplace commission and product inventory alerts.</p></div>
      </div>
      <div className="admin-card" style={{ maxWidth: 620, padding: 24 }}>
        <h2 style={{ marginTop: 0 }}>Platform commission</h2>
        <p className="muted">This single rate is used when new orders are placed. Past orders keep their saved commission rate.</p>
        {error && <p className="auth-error" role="alert">{error}</p>}
        {message && <p role="status" style={{ color: '#166534' }}>{message}</p>}
        {loading ? <div className="skeleton-card" style={{ height: 100 }} /> : (
          <form onSubmit={saveRate} className="auth-form">
            <div className="form-field">
              <label htmlFor="commission-rate">Commission rate (%)</label>
              <input
                id="commission-rate"
                type="number"
                min="0"
                max="100"
                step="0.01"
                value={commissionRate}
                onChange={event => setCommissionRate(event.target.value)}
                required
              />
            </div>
            <button type="submit" className="primary-button" disabled={savingCommission}>
              {savingCommission ? 'Saving...' : 'Save commission rate'}
            </button>
          </form>
        )}
      </div>
      <div className="admin-card" style={{ maxWidth: 620, padding: 24, marginTop: 20 }}>
        <h2 style={{ marginTop: 0 }}>Product inventory alerts</h2>
        <p className="muted">Products at or below this stock quantity will be highlighted in the admin product list. This does not change seller stock or stop purchases.</p>
        {loading ? <div className="skeleton-card" style={{ height: 100 }} /> : (
          <form onSubmit={saveInventoryThreshold} className="auth-form">
            <div className="form-field">
              <label htmlFor="low-stock-threshold">Low-stock alert when quantity is at or below</label>
              <input
                id="low-stock-threshold"
                type="number"
                min="1"
                max="10000"
                step="1"
                value={lowStockThreshold}
                onChange={event => setLowStockThreshold(event.target.value)}
                required
              />
            </div>
            <button type="submit" className="primary-button" disabled={savingInventory}>
              {savingInventory ? 'Saving...' : 'Save inventory threshold'}
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
