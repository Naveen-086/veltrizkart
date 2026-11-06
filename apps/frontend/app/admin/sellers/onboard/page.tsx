'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import {
  ArrowLeft, UserRound, Mail, Lock, Store, Phone,
  MapPin, FileText, CheckCircle, Loader2, Building2
} from 'lucide-react';
import { api } from '@/lib/api';

const INITIAL_FORM = {
  firstName: '',
  lastName: '',
  email: '',
  password: '',
  application: {
    shopName: '',
    contactPerson: '',
    phone: '',
    businessEmail: '',
    addressLine1: '',
    addressLine2: '',
    city: '',
    state: '',
    postalCode: '',
    country: 'India',
    description: '',
  },
};

export default function AdminOnboardSellerPage() {
  const [form, setForm] = useState(INITIAL_FORM);
  const [submitting, setSubmitting] = useState(false);
  const [success, setSuccess] = useState(false);
  const [error, setError] = useState('');
  const router = useRouter();

  const setUser = (field: string, value: string) =>
    setForm((f) => ({ ...f, [field]: value }));

  const setApp = (field: string, value: string) =>
    setForm((f) => ({ ...f, application: { ...f.application, [field]: value } }));

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      await api.admin.onboardSeller(form);
      setSuccess(true);
      setTimeout(() => router.push('/admin/sellers'), 2500);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to onboard seller. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  if (success) {
    return (
      <div className="admin-content">
        <div style={{ maxWidth: 480, margin: '80px auto', textAlign: 'center' }}>
          <div className="success-icon" style={{ marginBottom: 16 }}><CheckCircle size={48} style={{ color: 'var(--fk-blue)' }} /></div>
          <h2 style={{ marginBottom: 8 }}>Seller onboarded successfully!</h2>
          <p style={{ color: '#6b7280' }}>The seller account has been created and is ready to use. Redirecting…</p>
        </div>
      </div>
    );
  }

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div>
          <Link href="/admin/sellers" className="admin-back-link" style={{ display: 'inline-flex', alignItems: 'center', gap: 6, color: '#6b7280', fontSize: 14, marginBottom: 8, textDecoration: 'none' }}>
            <ArrowLeft size={14} /> Back to Sellers
          </Link>
          <h1>Onboard New Seller</h1>
          <p>Create a seller account directly — skips the application queue</p>
        </div>
      </div>

      {error && (
        <div className="auth-error" style={{ marginBottom: 20, borderRadius: 10, maxWidth: 700 }}>
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit}>
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 24, maxWidth: 900 }}>

          {/* ── Account credentials ── */}
          <div className="admin-card" style={{ padding: 28 }}>
            <div className="admin-card-header" style={{ marginBottom: 20 }}>
              <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><UserRound size={18} /> Account Details</h3>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
              <div className="form-row" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
                <div className="form-field">
                  <label>First name</label>
                  <div className="input-with-icon"><UserRound size={16} /><input value={form.firstName} onChange={(e) => setUser('firstName', e.target.value)} placeholder="First" required /></div>
                </div>
                <div className="form-field">
                  <label>Last name</label>
                  <div className="input-with-icon"><UserRound size={16} /><input value={form.lastName} onChange={(e) => setUser('lastName', e.target.value)} placeholder="Last" required /></div>
                </div>
              </div>
              <div className="form-field">
                <label>Login email</label>
                <div className="input-with-icon"><Mail size={16} /><input type="email" value={form.email} onChange={(e) => setUser('email', e.target.value)} placeholder="seller@example.com" required /></div>
              </div>
              <div className="form-field">
                <label>Temporary password</label>
                <div className="input-with-icon"><Lock size={16} /><input type="password" value={form.password} onChange={(e) => setUser('password', e.target.value)} placeholder="Min 8 characters" minLength={8} required /></div>
              </div>
            </div>
          </div>

          {/* ── Business info ── */}
          <div className="admin-card" style={{ padding: 28 }}>
            <div className="admin-card-header" style={{ marginBottom: 20 }}>
              <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><Store size={18} /> Business Info</h3>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
              <div className="form-field">
                <label>Shop / Business name</label>
                <div className="input-with-icon"><Store size={16} /><input value={form.application.shopName} onChange={(e) => setApp('shopName', e.target.value)} placeholder="My Awesome Store" required /></div>
              </div>
              <div className="form-field">
                <label>Contact person</label>
                <div className="input-with-icon"><UserRound size={16} /><input value={form.application.contactPerson} onChange={(e) => setApp('contactPerson', e.target.value)} placeholder="Full name" required /></div>
              </div>
              <div className="form-field">
                <label>Business phone</label>
                <div className="input-with-icon"><Phone size={16} /><input type="tel" value={form.application.phone} onChange={(e) => setApp('phone', e.target.value)} placeholder="+91 98765 43210" required /></div>
              </div>
              <div className="form-field">
                <label>Business email</label>
                <div className="input-with-icon"><Mail size={16} /><input type="email" value={form.application.businessEmail} onChange={(e) => setApp('businessEmail', e.target.value)} placeholder="business@store.com" required /></div>
              </div>
            </div>
          </div>

          {/* ── Address ── */}
          <div className="admin-card" style={{ padding: 28 }}>
            <div className="admin-card-header" style={{ marginBottom: 20 }}>
              <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><MapPin size={18} /> Business Address</h3>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
              <div className="form-field">
                <label>Address line 1</label>
                <div className="input-with-icon"><MapPin size={16} /><input value={form.application.addressLine1} onChange={(e) => setApp('addressLine1', e.target.value)} placeholder="Street / Building" required /></div>
              </div>
              <div className="form-field">
                <label>Address line 2 <span style={{ color: '#9ca3af', fontWeight: 400 }}>(optional)</span></label>
                <div className="input-with-icon"><MapPin size={16} /><input value={form.application.addressLine2} onChange={(e) => setApp('addressLine2', e.target.value)} placeholder="Floor, Suite, etc." /></div>
              </div>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
                <div className="form-field">
                  <label>City</label>
                  <input className="admin-input" value={form.application.city} onChange={(e) => setApp('city', e.target.value)} placeholder="City" required />
                </div>
                <div className="form-field">
                  <label>State</label>
                  <input className="admin-input" value={form.application.state} onChange={(e) => setApp('state', e.target.value)} placeholder="State" required />
                </div>
                <div className="form-field">
                  <label>Postal code</label>
                  <input className="admin-input" value={form.application.postalCode} onChange={(e) => setApp('postalCode', e.target.value)} placeholder="560001" required />
                </div>
                <div className="form-field">
                  <label>Country</label>
                  <input className="admin-input" value={form.application.country} onChange={(e) => setApp('country', e.target.value)} placeholder="India" required />
                </div>
              </div>
            </div>
          </div>

          {/* ── Description ── */}
          <div className="admin-card" style={{ padding: 28 }}>
            <div className="admin-card-header" style={{ marginBottom: 20 }}>
              <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><Building2 size={18} /> About the Business</h3>
            </div>
            <div className="form-field" style={{ height: 'calc(100% - 60px)' }}>
              <label>Business description <span style={{ color: '#9ca3af', fontWeight: 400 }}>(optional)</span></label>
              <textarea
                className="admin-input"
                value={form.application.description}
                onChange={(e) => setApp('description', e.target.value)}
                placeholder="Tell customers what this seller offers…"
                rows={7}
                maxLength={1000}
                style={{ resize: 'vertical', fontFamily: 'inherit' }}
              />
              <span style={{ fontSize: 12, color: '#9ca3af' }}>{form.application.description.length}/1000</span>
            </div>
          </div>
        </div>

        {/* ── Submit ── */}
        <div style={{ marginTop: 28, maxWidth: 900 }}>
          <button type="submit" className="primary-button" disabled={submitting} style={{ minWidth: 200, justifyContent: 'center' }}>
            {submitting
              ? <><Loader2 size={16} className="animate-spin" /> Creating seller account…</>
              : <><Store size={16} /> Onboard seller</>}
          </button>
          <Link href="/admin/sellers" style={{ marginLeft: 16, color: '#6b7280', fontSize: 14 }}>Cancel</Link>
        </div>
      </form>
    </div>
  );
}
