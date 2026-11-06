'use client';

import { useEffect, useState } from 'react';
import { MapPin, Save, UserRound } from 'lucide-react';
import { api } from '@/lib/api';

type CourierProfile = {
  id: number;
  firstName: string;
  lastName: string | null;
  email: string;
  businessName: string;
  contactName: string;
  phone: string;
  serviceAddress: string;
  serviceCity: string;
  serviceState: string;
};

export default function CourierProfilePage() {
  const [profile, setProfile] = useState<CourierProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    api.courier.profile()
      .then(({ data }) => {
        if (active) setProfile(data);
      })
      .catch((requestError: unknown) => {
        if (active) {
          setError(requestError instanceof Error ? requestError.message : 'Could not load your courier profile.');
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, []);

  const updateField = (field: keyof CourierProfile, value: string) => {
    setProfile(current => current ? { ...current, [field]: value } : current);
    setSaved(false);
  };

  const saveProfile = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!profile) return;
    setSaving(true);
    setError('');
    try {
      const { data } = await api.courier.updateProfile({
        firstName: profile.firstName,
        lastName: profile.lastName ?? '',
        businessName: profile.businessName,
        contactName: profile.contactName,
        phone: profile.phone,
        serviceAddress: profile.serviceAddress,
        serviceCity: profile.serviceCity,
        serviceState: profile.serviceState,
      });
      setProfile(data);
      setSaved(true);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not save your courier profile.');
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return <div className="admin-content"><div className="skeleton-card" style={{ height: 300 }} /></div>;
  }
  if (!profile) {
    return <div className="admin-content"><p className="auth-error" role="alert">{error || 'Courier profile unavailable.'}</p></div>;
  }

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div>
          <h1>Courier Profile</h1>
          <p>Manage your contact details and saved service address.</p>
        </div>
        <button className="primary-button" type="submit" form="courier-profile-form" disabled={saving}>
          <Save size={16} /> {saving ? 'Saving...' : saved ? 'Saved' : 'Save changes'}
        </button>
      </div>

      {error && <p className="auth-error" role="alert">{error}</p>}

      <form id="courier-profile-form" onSubmit={saveProfile}>
        <div className="admin-card" style={{ padding: 20, marginBottom: 20 }}>
          <h2 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><UserRound size={19} /> Contact information</h2>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 16 }}>
            <label className="form-field">First name
              <input className="admin-input" required maxLength={100} value={profile.firstName}
                onChange={event => updateField('firstName', event.target.value)} />
            </label>
            <label className="form-field">Last name
              <input className="admin-input" maxLength={100} value={profile.lastName ?? ''}
                onChange={event => updateField('lastName', event.target.value)} />
            </label>
            <label className="form-field">Business / courier name
              <input className="admin-input" required maxLength={150} value={profile.businessName}
                onChange={event => updateField('businessName', event.target.value)} />
            </label>
            <label className="form-field">Contact person
              <input className="admin-input" required maxLength={150} value={profile.contactName}
                onChange={event => updateField('contactName', event.target.value)} />
            </label>
            <label className="form-field">Phone
              <input className="admin-input" required type="tel" maxLength={30} value={profile.phone}
                onChange={event => updateField('phone', event.target.value)} />
            </label>
            <label className="form-field">Account email
              <input className="admin-input" type="email" value={profile.email} readOnly />
            </label>
          </div>
        </div>

        <div className="admin-card" style={{ padding: 20 }}>
          <h2 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><MapPin size={19} /> Saved service / current address</h2>
          <p className="muted">This is your saved base address, not live GPS tracking.</p>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 16 }}>
            <label className="form-field" style={{ gridColumn: '1 / -1' }}>Street address
              <input className="admin-input" required maxLength={500} value={profile.serviceAddress}
                onChange={event => updateField('serviceAddress', event.target.value)} />
            </label>
            <label className="form-field">City
              <input className="admin-input" required maxLength={100} value={profile.serviceCity}
                onChange={event => updateField('serviceCity', event.target.value)} />
            </label>
            <label className="form-field">State
              <input className="admin-input" required maxLength={100} value={profile.serviceState}
                onChange={event => updateField('serviceState', event.target.value)} />
            </label>
          </div>
        </div>
      </form>
    </div>
  );
}
