'use client';

import { useCallback, useEffect, useState } from 'react';
import { UserRound, Mail, Phone, Save } from 'lucide-react';
import { api } from '@/lib/api';
import type { User } from '@/types';

export default function ProfilePage() {
  const [user, setUser] = useState<User | null>(null);
  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadProfile = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await api.customer.me();
      setUser(res.data);
      setName(res.data.name);
      setPhone(res.data.phone ?? '');
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not load your profile.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void loadProfile(); }, [loadProfile]);

  const handleSave = async () => {
    setSaving(true);
    setError('');
    try {
      await api.customer.updateProfile({ name, phone });
      setSaved(true);
      setTimeout(() => setSaved(false), 2000);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not save your profile.');
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <div className="skeleton-card" style={{ height: 200 }} />;
  if (!user) return (
    <div className="empty-state">
      <p>{error || 'Could not load your profile.'}</p>
      <button className="primary-button" onClick={loadProfile}>Try again</button>
    </div>
  );

  return (
    <div>
      <div className="account-header"><h2>Profile</h2><p>Manage your personal information</p></div>
      {error && <div className="auth-error" role="alert">{error}</div>}
      <div className="profile-form">
        <div className="form-field"><label>Full name</label><div className="input-with-icon"><UserRound size={17} /><input value={name} onChange={(e) => setName(e.target.value)} /></div></div>
        <div className="form-field"><label>Email</label><div className="input-with-icon"><Mail size={17} /><input value={user.email} disabled /></div></div>
        <div className="form-field"><label>Phone</label><div className="input-with-icon"><Phone size={17} /><input value={phone} onChange={(e) => setPhone(e.target.value)} /></div></div>
        <button className="primary-button" onClick={handleSave} disabled={saving}>{saved ? 'Saved' : saving ? 'Saving...' : 'Save changes'} <Save size={16} /></button>
      </div>
    </div>
  );
}
