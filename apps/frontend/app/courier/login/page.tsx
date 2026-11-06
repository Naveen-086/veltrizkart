'use client';

import Link from 'next/link';
import { useState } from 'react';
import { useRouter } from 'next/navigation';
import { ArrowRight, Lock, Mail, Truck } from 'lucide-react';
import { api } from '@/lib/api';
import { loginSuccess } from '@/store/appSlice';
import { useAppDispatch } from '@/store/hooks';

export default function CourierLoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [activationNotice, setActivationNotice] = useState('');
  const [resendingActivation, setResendingActivation] = useState(false);
  const [loading, setLoading] = useState(false);
  const dispatch = useAppDispatch();
  const router = useRouter();

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setLoading(true);
    setError('');
    setActivationNotice('');
    try {
      const response = await api.courier.login(email, password);
      dispatch(loginSuccess(response.data));
      router.replace(response.data.user.role === 'COURIER_PARTNER' ? '/courier/dashboard' : '/courier/application-status');
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Sign in failed. Check your courier account details.');
    } finally {
      setLoading(false);
    }
  };

  const resendActivation = async () => {
    setResendingActivation(true);
    setActivationNotice('');
    setError('');
    try {
      const response = await api.courier.resendActivation(email);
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
        <div className="auth-intro"><h1>Courier Partner Sign In</h1><p>Access your partner application and delivery dashboard.</p></div>
        <div className="auth-panel">
          {error && <p className="auth-error" role="alert">{error}</p>}
          <form className="auth-form" onSubmit={submit}>
            <div className="form-field"><label htmlFor="courier-login-email">Email</label><div className="input-with-icon"><Mail size={18} /><input id="courier-login-email" type="email" autoComplete="email" value={email} onChange={event => setEmail(event.target.value)} required /></div></div>
            <div className="form-field"><label htmlFor="courier-login-password">Password</label><div className="input-with-icon"><Lock size={18} /><input id="courier-login-password" type="password" autoComplete="current-password" value={password} onChange={event => setPassword(event.target.value)} required /></div></div>
            <button type="submit" className="primary-button" disabled={loading}>{loading ? 'Signing in...' : 'Courier partner sign in'} <ArrowRight size={16} /></button>
          </form>
          <div style={{ textAlign: 'center', marginTop: 16 }}>
            <button type="button" className="text-link" onClick={() => void resendActivation()} disabled={resendingActivation || !email.trim()}>
              {resendingActivation ? 'Requesting activation link...' : 'Resend activation link'}
            </button>
            {activationNotice && <p className="muted" role="status">{activationNotice}</p>}
          </div>
          <p style={{ textAlign: 'center', marginTop: 24 }}>New courier partner? <Link href="/courier/apply" className="auth-link"><Truck size={15} /> Apply here</Link></p>
        </div>
      </div>
    </div>
  );
}
