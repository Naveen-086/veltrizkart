'use client';

import { useEffect, useState } from 'react';
import { Store, Mail, Phone, MapPin, FileText, Save, CheckCircle, User, Hash, Globe } from 'lucide-react';
import { api } from '@/lib/api';

interface SellerProfile {
  id: string;
  userId: string;
  shopName: string;
  contactPerson: string;
  phone: string;
  businessEmail: string;
  addressLine1: string;
  addressLine2: string;
  city: string;
  state: string;
  postalCode: string;
  country: string;
  description: string;
  isApproved?: boolean;
  payoutMethod?: 'UPI' | 'BANK';
  payoutDestinationMasked?: string;
}

export default function SellerProfilePage() {
  const [profile, setProfile] = useState<SellerProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState('');
  const [payoutMethod, setPayoutMethod] = useState<'UPI' | 'BANK' | ''>('');
  const [payoutVpa, setPayoutVpa] = useState('');
  const [bankAccountNumber, setBankAccountNumber] = useState('');
  const [bankIfsc, setBankIfsc] = useState('');

  useEffect(() => {
    api.seller.profile().then((res) => {
      setProfile(res.data as any);
      setPayoutMethod(res.data.payoutMethod === 'UPI' || res.data.payoutMethod === 'BANK'
        ? res.data.payoutMethod : '');
      setLoading(false);
    }).catch((requestError: unknown) => {
      setError(requestError instanceof Error ? requestError.message : 'Could not load the seller profile.');
      setLoading(false);
    });
  }, []);

  const handleSave = async () => {
    if (!profile) return;
    const payoutDetailsEntered = Boolean(payoutVpa.trim() || bankAccountNumber.trim() || bankIfsc.trim());
    if (payoutDetailsEntered && !payoutMethod) {
      setError('Select UPI or bank account before saving payout details.');
      return;
    }
    setSaving(true);
    try {
      setError('');
      const res = await api.seller.updateProfile({
        shopName: profile.shopName,
        contactPerson: profile.contactPerson,
        phone: profile.phone,
        businessEmail: profile.businessEmail,
        addressLine1: profile.addressLine1,
        addressLine2: profile.addressLine2,
        city: profile.city,
        state: profile.state,
        postalCode: profile.postalCode,
        country: profile.country,
        description: profile.description,
        ...(payoutDetailsEntered ? {
          payoutMethod: payoutMethod === 'UPI' ? 'UPI' : 'BANK',
          payoutVpa: payoutMethod === 'UPI' ? payoutVpa.trim() : undefined,
          bankAccountNumber: payoutMethod === 'BANK' ? bankAccountNumber.trim() : undefined,
          bankIfsc: payoutMethod === 'BANK' ? bankIfsc.trim() : undefined,
        } : {}),
      });
      setProfile(previous => previous ? { ...previous, ...res.data } : previous);
      setPayoutMethod(res.data.payoutMethod === 'UPI' || res.data.payoutMethod === 'BANK'
        ? res.data.payoutMethod : '');
      setPayoutVpa('');
      setBankAccountNumber('');
      setBankIfsc('');
      setSaved(true);
      setTimeout(() => setSaved(false), 2500);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save the seller profile.');
    } finally { setSaving(false); }
  };

  const set = (field: keyof SellerProfile, value: string) =>
    setProfile(prev => prev ? { ...prev, [field]: value } : prev);

  if (loading) return <div className="admin-content"><div className="skeleton-card" style={{ height: 300 }} /></div>;
  if (error) return <div className="admin-content"><div style={{ padding: 24, background: '#fef2f2', color: '#dc2626', borderRadius: 8 }}>{error}</div></div>;
  if (!profile) return null;

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div>
          <h1>Seller Profile</h1>
          <p>Your business account details</p>
        </div>
        <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
          {profile.isApproved && <span className="status-badge bg-blue-100 text-blue-700"><CheckCircle size={14} /> Approved</span>}
          <button className="primary-button" onClick={handleSave} disabled={saving}>
            {saved ? '✓ Saved' : saving ? 'Saving...' : 'Save changes'} <Save size={15} />
          </button>
        </div>
      </div>

      <div style={{ display: 'grid', gap: 20, gridTemplateColumns: '1fr 1fr' }}>
        {/* Store Info */}
        <div className="admin-card">
          <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><Store size={18} /> Store Information</h3>
          <div className="form-field">
            <label>Shop / Store name</label>
            <input className="admin-input" value={profile.shopName ?? ''} onChange={e => set('shopName', e.target.value)} />
          </div>
          <div className="form-field">
            <label>Contact person</label>
            <div className="input-with-icon"><User size={16} />
              <input value={profile.contactPerson ?? ''} onChange={e => set('contactPerson', e.target.value)} />
            </div>
          </div>
          <div className="form-field">
            <label>Business email</label>
            <div className="input-with-icon"><Mail size={16} />
              <input type="email" value={profile.businessEmail ?? ''} onChange={e => set('businessEmail', e.target.value)} />
            </div>
          </div>
          <div className="form-field">
            <label>Phone</label>
            <div className="input-with-icon"><Phone size={16} />
              <input value={profile.phone ?? ''} onChange={e => set('phone', e.target.value)} />
            </div>
          </div>
          <div className="form-field">
            <label>Business description</label>
            <textarea className="admin-input" rows={3} value={profile.description ?? ''} onChange={e => set('description', e.target.value)} placeholder="Tell customers about your business..." />
          </div>
        </div>

        {/* Address + Account Info */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          <div className="admin-card">
            <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><MapPin size={18} /> Business Address</h3>
            <div className="form-field">
              <label>Address line 1</label>
              <input className="admin-input" value={profile.addressLine1 ?? ''} onChange={e => set('addressLine1', e.target.value)} />
            </div>
            <div className="form-field">
              <label>Address line 2</label>
              <input className="admin-input" value={profile.addressLine2 ?? ''} onChange={e => set('addressLine2', e.target.value)} />
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
              <div className="form-field">
                <label>City</label>
                <input className="admin-input" value={profile.city ?? ''} onChange={e => set('city', e.target.value)} />
              </div>
              <div className="form-field">
                <label>State</label>
                <input className="admin-input" value={profile.state ?? ''} onChange={e => set('state', e.target.value)} />
              </div>
              <div className="form-field">
                <label>Postal code</label>
                <input className="admin-input" value={profile.postalCode ?? ''} onChange={e => set('postalCode', e.target.value)} />
              </div>
              <div className="form-field">
                <label>Country</label>
                <div className="input-with-icon"><Globe size={15} />
                  <input value={profile.country ?? 'India'} onChange={e => set('country', e.target.value)} />
                </div>
              </div>
            </div>
          </div>

          <div className="admin-card">
            <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><Hash size={18} /> Cashfree Payout Destination</h3>
            <p style={{ color: '#6b7280', fontSize: 13, margin: '8px 0 16px' }}>
              Add a UPI ID or bank account to receive seller settlements.
              {profile.payoutDestinationMasked ? ` Saved destination: ${profile.payoutDestinationMasked}.` : ''}
              {' '}Account details are sent to Cashfree and are not stored in your profile.
            </p>
            <div className="form-field">
              <label>Payout method</label>
              <select
                className="admin-input"
                value={payoutMethod}
                onChange={e => {
                  setPayoutMethod(e.target.value as 'UPI' | 'BANK' | '');
                  setPayoutVpa('');
                  setBankAccountNumber('');
                  setBankIfsc('');
                }}
              >
                <option value="">Select a method</option>
                <option value="UPI">UPI ID</option>
                <option value="BANK">Bank account</option>
              </select>
            </div>
            {payoutMethod === 'UPI' && (
              <div className="form-field">
                <label>UPI ID</label>
                <input
                  className="admin-input"
                  value={payoutVpa}
                  onChange={e => setPayoutVpa(e.target.value)}
                  placeholder="name@bank"
                  autoComplete="off"
                />
              </div>
            )}
            {payoutMethod === 'BANK' && (
              <>
                <div className="form-field">
                  <label>Bank account number</label>
                  <input
                    className="admin-input"
                    value={bankAccountNumber}
                    onChange={e => setBankAccountNumber(e.target.value)}
                    autoComplete="off"
                  />
                </div>
                <div className="form-field">
                  <label>IFSC code</label>
                  <input
                    className="admin-input"
                    value={bankIfsc}
                    onChange={e => setBankIfsc(e.target.value.toUpperCase())}
                    autoComplete="off"
                  />
                </div>
              </>
            )}
          </div>

          {/* Account Meta */}
          <div className="admin-card">
            <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><FileText size={18} /> Account Details</h3>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {[
                { label: 'Seller ID', value: String(profile.id ?? '—') },
                { label: 'User ID', value: String(profile.userId ?? '—') },
              ].map(({ label, value }) => (
                <div key={label} style={{ display: 'flex', justifyContent: 'space-between', padding: '10px 0', borderBottom: '1px solid var(--line)', fontSize: 13 }}>
                  <span style={{ color: '#6b7280' }}>{label}</span>
                  <strong style={{ fontFamily: 'monospace' }}>{value}</strong>
                </div>
              ))}
              <div style={{ display: 'flex', justifyContent: 'space-between', padding: '10px 0', fontSize: 13 }}>
                <span style={{ color: '#6b7280' }}>Account status</span>
                <span className={`status-badge ${profile.isApproved ? 'bg-blue-100 text-blue-700' : 'bg-amber-100 text-amber-700'}`}>
                  {profile.isApproved ? 'Approved' : 'Pending'}
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
