'use client';

import { useEffect, useState } from 'react';
import { Plus, MapPin, X, Check, Star } from 'lucide-react';
import { api } from '@/lib/api';
import type { Address } from '@/types';

export default function AddressesPage() {
  const [addresses, setAddresses] = useState<Address[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [requestVersion, setRequestVersion] = useState(0);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState({
    name: '', phone: '', addressLine1: '', addressLine2: '', city: '', state: '',
    postalCode: '', country: 'India', latitude: null as number | null, longitude: null as number | null,
  });

  useEffect(() => {
    setLoading(true);
    setError('');
    api.customer.getAddresses()
      .then((res) => setAddresses(res.data))
      .catch((requestError: unknown) => {
        setError(requestError instanceof Error ? requestError.message : 'Could not load saved addresses.');
      })
      .finally(() => setLoading(false));
  }, [requestVersion]);

  const handleAdd = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSaving(true);
    setError('');
    try {
      const address = {
        ...form,
        name: form.name.trim(),
        phone: form.phone.trim(),
        addressLine1: form.addressLine1.trim(),
        addressLine2: form.addressLine2.trim(),
        city: form.city.trim(),
        state: form.state.trim(),
        postalCode: form.postalCode.trim(),
        country: form.country.trim() || 'India',
        isDefault: addresses.length === 0,
      };
      const missingFields = [
        ['name', 'Full name'],
        ['phone', 'Phone'],
        ['addressLine1', 'Address line 1'],
        ['city', 'City'],
        ['state', 'State'],
        ['postalCode', 'Postal code'],
      ] as const;
      const missing = missingFields
        .filter(([field]) => !address[field])
        .map(([, label]) => label);
      if (missing.length) {
        setError(`Please complete the required fields: ${missing.join(', ')}.`);
        return;
      }

      await api.customer.addAddress(address);
      const res = await api.customer.getAddresses();
      setAddresses(res.data);
      setShowForm(false);
      setForm({
        name: '', phone: '', addressLine1: '', addressLine2: '', city: '', state: '',
        postalCode: '', country: 'India', latitude: null, longitude: null,
      });
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not save this address.');
    } finally {
      setSaving(false);
    }
  };

  const handleSetDefault = async (id: string) => {
    setError('');
    try {
      await api.customer.setDefaultAddress(id);
      const res = await api.customer.getAddresses();
      setAddresses(res.data);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not update the default address.');
    }
  };

  if (loading) return <div className="skeleton-card" style={{ height: 200 }} />;
  if (error && addresses.length === 0 && !showForm) return (
    <div className="empty-state">
      <p role="alert">{error}</p>
      <button className="primary-button" onClick={() => setRequestVersion((version) => version + 1)}>Try again</button>
    </div>
  );

  return (
    <div>
      <div className="account-header"><h2>Addresses</h2><button className="primary-button" onClick={() => setShowForm((v) => !v)}><Plus size={16} /> Add address</button></div>
      {error && <div className="auth-error" role="alert">{error}</div>}
      {showForm && (
        <form className="address-form" onSubmit={(event) => void handleAdd(event)}>
          <p className="muted">Enter your address details below.</p>
          <div className="form-grid">
            <div className="form-field"><label htmlFor="address-name">Full name</label><input id="address-name" autoComplete="name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} maxLength={150} required /></div>
            <div className="form-field"><label htmlFor="address-phone">Phone</label><input id="address-phone" type="tel" autoComplete="tel" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} maxLength={30} required /></div>
            <div className="form-field full"><label htmlFor="address-line-1">Address line 1</label><input id="address-line-1" autoComplete="address-line1" value={form.addressLine1} onChange={(e) => setForm({ ...form, addressLine1: e.target.value })} maxLength={255} required /></div>
            <div className="form-field full"><label htmlFor="address-line-2">Address line 2</label><input id="address-line-2" autoComplete="address-line2" value={form.addressLine2} onChange={(e) => setForm({ ...form, addressLine2: e.target.value })} maxLength={255} /></div>
            <div className="form-field"><label htmlFor="address-city">City</label><input id="address-city" autoComplete="address-level2" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} maxLength={100} required /></div>
            <div className="form-field"><label htmlFor="address-state">State</label><input id="address-state" autoComplete="address-level1" value={form.state} onChange={(e) => setForm({ ...form, state: e.target.value })} maxLength={100} required /></div>
            <div className="form-field"><label htmlFor="address-postal-code">Postal code</label><input id="address-postal-code" autoComplete="postal-code" value={form.postalCode} onChange={(e) => setForm({ ...form, postalCode: e.target.value })} maxLength={20} required /></div>
            <div className="form-field"><label htmlFor="address-country">Country</label><input id="address-country" autoComplete="country-name" value={form.country} onChange={(e) => setForm({ ...form, country: e.target.value })} maxLength={100} /></div>
          </div>
          <div className="form-actions"><button type="submit" className="primary-button" disabled={saving}>{saving ? 'Saving...' : <><Check size={16} /> Save address</>}</button><button type="button" className="ghost-button" onClick={() => setShowForm(false)}><X size={16} /> Cancel</button></div>
        </form>
      )}
      <div className="address-list">
        {addresses.map((addr) => (
          <div key={addr.id} className="address-card">
            <div className="address-card-icon"><MapPin size={18} /></div>
            <div className="address-card-body">
              <div className="address-card-header"><strong>{addr.name}</strong>{addr.isDefault && <span className="default-badge"><Star size={11} /> Default</span>}</div>
              <p>{addr.addressLine1}{addr.addressLine2 ? `, ${addr.addressLine2}` : ''}</p>
              <p>{addr.city}, {addr.state} {addr.postalCode}</p>
              <p>{addr.country} · {addr.phone}</p>
            </div>
            {!addr.isDefault && <button className="text-link" onClick={() => handleSetDefault(addr.id)}>Set default</button>}
          </div>
        ))}
      </div>
    </div>
  );
}
