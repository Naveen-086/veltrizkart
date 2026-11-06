'use client';

import Link from 'next/link';
import { useState } from 'react';
import { ArrowRight, MapPin, Truck } from 'lucide-react';
import { api } from '@/lib/api';

export default function CourierApplicationPage() {
  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    password: '',
    businessName: '',
    phone: '',
    serviceAddress: '',
    serviceCity: '',
    serviceState: '',
  });
  const [location, setLocation] = useState<{ latitude: number; longitude: number } | null>(null);
  const [locating, setLocating] = useState(false);
  const [saving, setSaving] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [activationEmailSent, setActivationEmailSent] = useState(false);
  const [resendingActivation, setResendingActivation] = useState(false);
  const [activationNotice, setActivationNotice] = useState('');
  const [error, setError] = useState('');

  const findServiceLocation = () => {
    if (!navigator.geolocation) {
      return;
    }
    setError('');
    setLocating(true);
    navigator.geolocation.getCurrentPosition(
      ({ coords }) => {
        setLocation({ latitude: coords.latitude, longitude: coords.longitude });
        setLocating(false);
      },
      () => {
        setLocating(false);
      },
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 60000 },
    );
  };

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setSaving(true);
    setError('');
    try {
      const response = await api.courier.register({
        ...form,
        ...(location ?? {}),
      });
      setActivationEmailSent(response.data.activationEmailSent);
      setSubmitted(true);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not submit your application.');
    } finally {
      setSaving(false);
    }
  };

  const resendActivation = async () => {
    setResendingActivation(true);
    setActivationNotice('');
    try {
      const response = await api.courier.resendActivation(form.email);
      setActivationNotice(response.data.message);
    } catch (requestError) {
      setActivationNotice(requestError instanceof Error
        ? requestError.message
        : 'Could not request an activation link. Try again later.');
    } finally {
      setResendingActivation(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-shell">
        <Link className="auth-brand" href="/" aria-label="VeltrizKart home">
          <img className="brand-logo" src="/veltrizkart-logo-main-removebg-preview.png" alt="VeltrizKart" />
        </Link>
        <div className="auth-intro">
          <h1>Courier Partner Registration</h1>
          <p>Enter your service address and service city/state so orders can be matched to the correct local courier. Approved partners get a dedicated dashboard and delivery assignments.</p>
        </div>
        <div className="auth-panel">
          {error && <p className="auth-error" role="alert">{error}</p>}
          {submitted ? (
            <div className="auth-form">
              <h2>Application submitted</h2>
              <p>Your separate courier account is pending admin review. Email verification is required before courier sign-in.</p>
              {activationEmailSent
                ? <p role="status">An activation link was sent to <strong>{form.email}</strong>. Check your inbox and spam folder.</p>
                : <p className="auth-error" role="alert">Your application was saved, but we could not send the activation email. The email service configuration must be fixed before a link can arrive.</p>}
              {activationNotice && <p role="status">{activationNotice}</p>}
              <button type="button" className="secondary-button" onClick={() => void resendActivation()} disabled={resendingActivation}>
                {resendingActivation ? 'Requesting link...' : 'Resend activation link'}
              </button>
              <Link href="/courier/login" className="primary-button">Courier partner sign in <ArrowRight size={16} /></Link>
            </div>
          ) : (
            <form className="auth-form" onSubmit={submit}>
              <h2>Courier login details</h2>
              <div className="form-field"><label htmlFor="courier-first-name">First name</label><input id="courier-first-name" autoComplete="given-name" value={form.firstName} onChange={event => setForm({ ...form, firstName: event.target.value })} maxLength={100} required /></div>
              <div className="form-field"><label htmlFor="courier-last-name">Last name</label><input id="courier-last-name" autoComplete="family-name" value={form.lastName} onChange={event => setForm({ ...form, lastName: event.target.value })} maxLength={100} /></div>
              <div className="form-field"><label htmlFor="courier-email">Email</label><input id="courier-email" type="email" autoComplete="email" value={form.email} onChange={event => setForm({ ...form, email: event.target.value })} maxLength={255} required /></div>
              <div className="form-field"><label htmlFor="courier-password">Password</label><input id="courier-password" type="password" autoComplete="new-password" value={form.password} onChange={event => setForm({ ...form, password: event.target.value })} minLength={8} maxLength={100} required /></div>

              <h2 style={{ marginTop: 16 }}>Service details</h2>
              <p className="muted">Your contact name comes from your account name. Add a business name only if you represent a courier company.</p>
              <div className="form-field"><label htmlFor="courier-business">Business / partner name (optional)</label><input id="courier-business" value={form.businessName} onChange={event => setForm({ ...form, businessName: event.target.value })} maxLength={150} /></div>
              <div className="form-field"><label htmlFor="courier-phone">Phone</label><input id="courier-phone" type="tel" autoComplete="tel" value={form.phone} onChange={event => setForm({ ...form, phone: event.target.value })} maxLength={30} required /></div>
              <div className="form-field"><label htmlFor="courier-address">Service address</label><input id="courier-address" autoComplete="street-address" value={form.serviceAddress} onChange={event => setForm({ ...form, serviceAddress: event.target.value })} maxLength={500} required /></div>
              <div className="form-field"><label htmlFor="courier-city">Service city</label><input id="courier-city" autoComplete="address-level2" value={form.serviceCity} onChange={event => setForm({ ...form, serviceCity: event.target.value })} maxLength={100} required /></div>
              <div className="form-field"><label htmlFor="courier-state">State</label><input id="courier-state" autoComplete="address-level1" value={form.serviceState} onChange={event => setForm({ ...form, serviceState: event.target.value })} maxLength={100} required /></div>
              <div className="form-field">
                <label>GPS location (optional)</label>
                <button type="button" className="secondary-button" onClick={findServiceLocation} disabled={locating}>
                  <MapPin size={16} /> {locating ? 'Finding location...' : 'Use current location'}
                </button>
                {location && <small>Location set: {location.latitude.toFixed(5)}, {location.longitude.toFixed(5)}</small>}
                {!location && <small>City and state are used for service-area matching. You can submit without GPS.</small>}
              </div>
              <button type="submit" className="primary-button" disabled={saving || locating}>
                {saving ? 'Submitting...' : 'Create courier account and apply'} <Truck size={16} />
              </button>
              <p className="muted">Email and password create your separate courier sign-in. Your service city and state determine which sellers you can serve. Email verification and admin approval are required before delivery access is enabled.</p>
              <p style={{ textAlign: 'center' }}>Already applied? <Link href="/courier/login" className="auth-link">Courier partner sign in</Link></p>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
