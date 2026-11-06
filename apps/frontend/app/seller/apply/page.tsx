'use client';

import { useState } from 'react';
import Link from 'next/link';
import { Store, Mail, Phone, MapPin, ArrowRight, CheckCircle } from 'lucide-react';
import { api } from '@/lib/api';

export default function SellerApplyPage() {
  const [form, setForm] = useState({
    shopName: '', contactPerson: '', phone: '', businessEmail: '', addressLine1: '',
    addressLine2: '', city: '', state: '', postalCode: '', country: 'India', description: '',
  });
  const [submitting, setSubmitting] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      await api.seller.submitApplication(form);
      setSubmitted(true);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to submit your application.');
    } finally {
      setSubmitting(false);
    }
  };

  if (submitted) {
    return (
      <div className="auth-page">
        <div className="auth-card">
          <div className="success-icon"><CheckCircle size={36} /></div>
          <h1>Application submitted</h1>
          <p className="auth-subtitle">Your seller application is under review. You can continue shopping while our team reviews it.</p>
          <p className="auth-footer"><Link href="/">Return to the store</Link></p>
        </div>
      </div>
    );
  }

  return (
    <div className="auth-page">
      <div className="auth-card">
        <Link className="brand" href="/"><img className="brand-logo" src="/veltrizkart-logo-main-removebg-preview.png" alt="VeltrizKart" /></Link>
        <h1>Become a seller</h1>
        <p className="auth-subtitle">Submit your business details to start selling on Veltrizkart</p>
        <form onSubmit={handleSubmit} className="auth-form">
          {error && <div className="auth-error">{error}</div>}
          <div className="form-field">
            <label>Shop name</label>
            <div className="input-with-icon"><Store size={17} /><input value={form.shopName} onChange={(e) => setForm({ ...form, shopName: e.target.value })} required /></div>
          </div>
          <div className="form-field">
            <label>Contact person</label>
            <input value={form.contactPerson} onChange={(e) => setForm({ ...form, contactPerson: e.target.value })} required />
          </div>
          <div className="form-field">
            <label>Phone</label>
            <div className="input-with-icon"><Phone size={17} /><input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} required /></div>
          </div>
          <div className="form-field">
            <label>Business email</label>
            <div className="input-with-icon"><Mail size={17} /><input type="email" value={form.businessEmail} onChange={(e) => setForm({ ...form, businessEmail: e.target.value })} required /></div>
          </div>
          <div className="form-field">
            <label>Address</label>
            <div className="input-with-icon"><MapPin size={17} /><input value={form.addressLine1} onChange={(e) => setForm({ ...form, addressLine1: e.target.value })} required /></div>
          </div>
          <div className="form-field">
            <label>City</label>
            <input value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} required />
          </div>
          <div className="form-field">
            <label>State</label>
            <input value={form.state} onChange={(e) => setForm({ ...form, state: e.target.value })} required />
          </div>
          <div className="form-field">
            <label>Postal code</label>
            <input value={form.postalCode} onChange={(e) => setForm({ ...form, postalCode: e.target.value })} required />
          </div>
          <div className="form-field">
            <label>Business description</label>
            <textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} rows={3} />
          </div>
          <button type="submit" className="primary-button" disabled={submitting}>
            {submitting ? 'Submitting...' : 'Submit application'} <ArrowRight size={16} />
          </button>
        </form>
        <p className="auth-footer"><Link href="/seller/dashboard">Go to seller dashboard</Link></p>
      </div>
    </div>
  );
}
