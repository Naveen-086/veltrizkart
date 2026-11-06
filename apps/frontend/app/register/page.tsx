'use client';

import Link from 'next/link';
import { useState } from 'react';
import { useRouter } from 'next/navigation';
import { UserRound, Mail, Lock, Phone, ArrowRight, Loader2, Eye, EyeOff } from 'lucide-react';
import { api } from '@/lib/api';

export default function RegisterPage() {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [registered, setRegistered] = useState(false);
  const router = useRouter();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      await api.auth.register({ name, email, password, phone, role: 'CUSTOMER' });
      setRegistered(true);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Registration failed. Try again.');
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-shell">
        <Link className="auth-brand" href="/" aria-label="VeltrizKart home"><img className="brand-logo" src="/veltrizkart-logo-main-removebg-preview.png" alt="VeltrizKart" /></Link>
        <div className="auth-intro">
          <h1>Create your account</h1>
          <p>Join VeltrizKart as a customer to start shopping</p>
        </div>
        <div className="auth-panel">

          {error && <div className="auth-error">{error}</div>}

          {registered ? (
            <div className="auth-form">
              <p>Your account has been created. Sign in with your email and password to receive an activation link.</p>
              <button type="button" className="primary-button" onClick={() => router.push('/login')}>
                Continue to Sign In <ArrowRight size={16} />
              </button>
            </div>
          ) : <form onSubmit={handleSubmit} className="auth-form">
            <div className="form-field">
              <label htmlFor="register-name">Full Name</label>
              <div className="input-with-icon"><UserRound size={18} /><input id="register-name" value={name} onChange={(e) => setName(e.target.value)} placeholder="Naveen S" autoComplete="name" required /></div>
            </div>
            <div className="form-field">
              <label htmlFor="register-email">Email</label>
              <div className="input-with-icon"><Mail size={18} /><input id="register-email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="you@example.com" autoComplete="email" required /></div>
            </div>
            <div className="form-field">
              <label htmlFor="register-phone">Phone (optional)</label>
              <div className="input-with-icon"><Phone size={18} /><input id="register-phone" type="tel" value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="+91 98765 43210" autoComplete="tel" maxLength={30} /></div>
            </div>
            <div className="form-field">
              <label htmlFor="register-password">Password</label>
              <div className="input-with-icon"><Lock size={18} /><input id="register-password" type={showPassword ? 'text' : 'password'} value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Min. 8 characters" autoComplete="new-password" required minLength={8} /><button className="password-toggle" type="button" onClick={() => setShowPassword((visible) => !visible)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={18} /> : <Eye size={18} />}</button></div>
            </div>
            <p className="register-note">You&apos;re registering as a <strong>Customer</strong>. Seller accounts are created by a VeltrizKart administrator.</p>
            <button type="submit" className="primary-button" disabled={loading}>
              {loading ? <><Loader2 size={16} className="animate-spin" /> Creating account...</> : <>Create Account <ArrowRight size={16} /></>}
            </button>
          </form>}

          <div style={{ textAlign: 'center', marginTop: '24px' }}>
            <span>Already have an account? </span><Link href="/login" className="auth-link">Sign in</Link>
          </div>
        </div>
      </div>
    </div>
  );
}
