'use client';

import { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { useParams } from 'next/navigation';
import { ArrowLeft, Building2, MapPin, Save, Shield, Store, UserRound } from 'lucide-react';
import { api } from '@/lib/api';
import type { AdminSeller } from '@/types';
import { formatDate } from '@/lib/format';
import { useAppFeedback } from '@/lib/app-feedback';

type EditableSellerFields = Pick<AdminSeller,
  'shopName' | 'contactPerson' | 'phone' | 'businessEmail' | 'addressLine1' |
  'addressLine2' | 'city' | 'state' | 'postalCode' | 'country' | 'description'
>;

export default function AdminSellerDetailPage() {
  const params = useParams<{ id: string }>();
  const feedback = useAppFeedback();
  const [seller, setSeller] = useState<AdminSeller | null>(null);
  const [form, setForm] = useState<EditableSellerFields | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [changingStatus, setChangingStatus] = useState(false);
  const [payoutMethod, setPayoutMethod] = useState<'UPI' | 'BANK' | ''>('');
  const [payoutVpa, setPayoutVpa] = useState('');
  const [bankAccountNumber, setBankAccountNumber] = useState('');
  const [bankIfsc, setBankIfsc] = useState('');
  const [error, setError] = useState('');

  const loadSeller = useCallback(async () => {
    setError('');
    try {
      const response = await api.admin.getSeller(params.id);
      setSeller(response.data);
      setForm({
        shopName: response.data.shopName,
        contactPerson: response.data.contactPerson,
        phone: response.data.phone,
        businessEmail: response.data.businessEmail,
        addressLine1: response.data.addressLine1,
        addressLine2: response.data.addressLine2 ?? '',
        city: response.data.city,
        state: response.data.state,
        postalCode: response.data.postalCode,
        country: response.data.country,
        description: response.data.description ?? '',
      });
      setPayoutMethod(response.data.payoutMethod ?? '');
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : 'Could not load seller details.');
    } finally {
      setLoading(false);
    }
  }, [params.id]);

  useEffect(() => {
    void loadSeller();
  }, [loadSeller]);

  const setField = (field: keyof EditableSellerFields, value: string) => {
    setForm(current => current ? { ...current, [field]: value } : current);
  };

  const handleSave = async () => {
    if (!form || !seller) return;
    const hasPayoutDetails = Boolean(payoutVpa.trim() || bankAccountNumber.trim() || bankIfsc.trim());
    if (hasPayoutDetails && !payoutMethod) {
      feedback.error('Select a payout method', 'Choose UPI or bank transfer before entering payout details.');
      return;
    }
    const payoutUpdate = hasPayoutDetails && payoutMethod === 'UPI'
      ? { payoutMethod: 'UPI' as const, payoutVpa: payoutVpa.trim() }
      : hasPayoutDetails && payoutMethod === 'BANK'
        ? {
          payoutMethod: 'BANK' as const,
          bankAccountNumber: bankAccountNumber.trim(),
          bankIfsc: bankIfsc.trim(),
        }
        : {};
    setSaving(true);
    try {
      const response = await api.admin.updateSeller(String(seller.id), {
        ...form,
        ...payoutUpdate,
      });
      setSeller(response.data);
      setPayoutMethod(response.data.payoutMethod ?? '');
      setPayoutVpa('');
      setBankAccountNumber('');
      setBankIfsc('');
      feedback.success('Seller details updated');
    } catch (saveError) {
      feedback.error('Could not update seller details', saveError instanceof Error ? saveError.message : 'Please try again.');
    } finally {
      setSaving(false);
    }
  };

  const handleStatusChange = async () => {
    if (!seller) return;
    const status = seller.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    const action = status === 'ACTIVE' ? 'activate' : 'suspend';
    if (!await feedback.confirm(`${action === 'activate' ? 'Activate' : 'Suspend'} ${seller.shopName}?`, `${action} seller`)) return;
    setChangingStatus(true);
    try {
      await api.admin.updateSellerStatus(String(seller.userId), status);
      await loadSeller();
      feedback.success(`Seller ${action}d`);
    } catch (statusError) {
      feedback.error(`Could not ${action} seller`, statusError instanceof Error ? statusError.message : 'Please try again.');
    } finally {
      setChangingStatus(false);
    }
  };

  if (loading) return <div className="admin-content"><div className="skeleton-card" style={{ height: 300 }} /></div>;
  if (error || !seller || !form) {
    return (
      <div className="admin-content">
        <Link href="/admin/sellers" className="back-link"><ArrowLeft size={16} /> Back to sellers</Link>
        <div className="empty-state"><p role="alert">{error || 'Seller not found.'}</p><button className="primary-button" onClick={() => { setLoading(true); void loadSeller(); }}>Try again</button></div>
      </div>
    );
  }

  return (
    <div className="admin-content">
      <Link href="/admin/sellers" className="back-link"><ArrowLeft size={16} /> Back to sellers</Link>
      <div className="admin-page-header">
        <div>
          <h1>{seller.shopName}</h1>
          <p>Seller account and business details · joined {formatDate(seller.createdAt)}</p>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <span className={`status-badge ${seller.status === 'ACTIVE' ? 'bg-blue-100 text-blue-700' : 'bg-red-100 text-red-700'}`}>{seller.status}</span>
          <button className="secondary-button" onClick={() => void handleStatusChange()} disabled={changingStatus}>
            <Shield size={15} /> {changingStatus ? 'Updating...' : seller.status === 'ACTIVE' ? 'Suspend seller' : 'Activate seller'}
          </button>
          <button className="primary-button" onClick={() => void handleSave()} disabled={saving}>
            <Save size={15} /> {saving ? 'Saving...' : 'Save changes'}
          </button>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: 20 }}>
        <div className="admin-card">
          <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><Store size={18} /> Business details</h3>
          <div className="form-field"><label>Shop name</label><input className="admin-input" value={form.shopName} onChange={event => setField('shopName', event.target.value)} /></div>
          <div className="form-field"><label>Contact person</label><input className="admin-input" value={form.contactPerson} onChange={event => setField('contactPerson', event.target.value)} /></div>
          <div className="form-field"><label>Business email</label><input className="admin-input" type="email" value={form.businessEmail} onChange={event => setField('businessEmail', event.target.value)} /></div>
          <div className="form-field"><label>Business phone</label><input className="admin-input" value={form.phone} onChange={event => setField('phone', event.target.value)} /></div>
          <div className="form-field"><label>Description</label><textarea className="admin-input" rows={4} value={form.description ?? ''} onChange={event => setField('description', event.target.value)} /></div>
        </div>

        <div className="admin-card">
          <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><UserRound size={18} /> Login account</h3>
          <div className="form-field"><label>Account holder</label><input className="admin-input" value={`${seller.accountFirstName} ${seller.accountLastName ?? ''}`.trim()} readOnly /></div>
          <div className="form-field"><label>Login email</label><input className="admin-input" value={seller.accountEmail} readOnly /></div>
          <div className="form-field"><label>Account phone</label><input className="admin-input" value={seller.accountPhone ?? ''} readOnly /></div>
          <p className="muted">Login credentials are read-only here. Reset credentials through the account-management process.</p>
          <h3 style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 24 }}><MapPin size={18} /> Business address</h3>
          <div className="form-field"><label>Address line 1</label><input className="admin-input" value={form.addressLine1} onChange={event => setField('addressLine1', event.target.value)} /></div>
          <div className="form-field"><label>Address line 2</label><input className="admin-input" value={form.addressLine2 ?? ''} onChange={event => setField('addressLine2', event.target.value)} /></div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
            <div className="form-field"><label>City</label><input className="admin-input" value={form.city} onChange={event => setField('city', event.target.value)} /></div>
            <div className="form-field"><label>State</label><input className="admin-input" value={form.state} onChange={event => setField('state', event.target.value)} /></div>
            <div className="form-field"><label>Postal code</label><input className="admin-input" value={form.postalCode} onChange={event => setField('postalCode', event.target.value)} /></div>
            <div className="form-field"><label>Country</label><input className="admin-input" value={form.country} onChange={event => setField('country', event.target.value)} /></div>
          </div>
        </div>

        <div className="admin-card">
          <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}><Building2 size={18} /> Payout destination</h3>
          <p><strong>Current method:</strong> {seller.payoutMethod ?? 'Not configured'}</p>
          <p><strong>Registered destination:</strong> {seller.payoutDestinationMasked ?? 'Not configured'}</p>
          <p className="muted">For security, the registered account details are masked. Enter new details only to replace the payout destination.</p>
          <div className="form-field">
            <label>New payout method</label>
            <select className="admin-input" value={payoutMethod} onChange={event => setPayoutMethod(event.target.value as 'UPI' | 'BANK' | '')}>
              <option value="">Keep current destination</option>
              <option value="UPI">UPI</option>
              <option value="BANK">Bank transfer</option>
            </select>
          </div>
          {payoutMethod === 'UPI' && <div className="form-field"><label>New UPI ID</label><input className="admin-input" value={payoutVpa} onChange={event => setPayoutVpa(event.target.value)} autoComplete="off" /></div>}
          {payoutMethod === 'BANK' && (
            <>
              <div className="form-field"><label>New bank account number</label><input className="admin-input" value={bankAccountNumber} onChange={event => setBankAccountNumber(event.target.value)} autoComplete="off" /></div>
              <div className="form-field"><label>New IFSC</label><input className="admin-input" value={bankIfsc} onChange={event => setBankIfsc(event.target.value)} autoComplete="off" /></div>
            </>
          )}
          <p className="muted">Last updated {formatDate(seller.updatedAt)}</p>
        </div>
      </div>
    </div>
  );
}
