'use client';

import Link from 'next/link';
import { useCallback, useState } from 'react';
import { useRouter } from 'next/navigation';
import { Mail, Lock, ArrowRight, Loader2, Eye, EyeOff } from 'lucide-react';
import { useAppDispatch } from '@/store/hooks';
import { loginSuccess } from '@/store/appSlice';
import { api } from '@/lib/api';
import { WelcomeAnimation } from '@/components/welcome-animation';

const roleRedirects: Record<string, string> = {
  CUSTOMER: '/',
  SELLER: '/seller/dashboard',
  COURIER_APPLICANT: '/courier/application-status',
  COURIER_PARTNER: '/courier/dashboard',
  ADMIN: '/admin/dashboard',
  SUPER_ADMIN: '/admin/dashboard',
};

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [welcome, setWelcome] = useState<{ name: string; destination: string } | null>(null);
  const dispatch = useAppDispatch();
  const router = useRouter();

  const handleWelcomeComplete = useCallback(() => {
    if (welcome) router.push(welcome.destination);
  }, [router, welcome]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      const res = await api.auth.login(email, password);
      dispatch(loginSuccess(res.data));
      const requestedRedirect = new URLSearchParams(window.location.search).get('redirect');
      const redirect = requestedRedirect?.startsWith('/')
        && !requestedRedirect.startsWith('//')
        && !requestedRedirect.includes('\\')
        ? requestedRedirect
        : roleRedirects[res.data.user.role] ?? '/';
      setWelcome({ name: res.data.user.name?.trim() || 'there', destination: redirect });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login failed. Check your credentials.');
      setLoading(false);
    }
  };

  if (welcome) return <WelcomeAnimation name={welcome.name} onComplete={handleWelcomeComplete} />;

  return (
    <div className="auth-page">
      <div className="auth-shell">
        <Link className="auth-brand" href="/" aria-label="VeltrizKart home"><img className="brand-logo" src="/veltrizkart-logo-main-removebg-preview.png" alt="VeltrizKart" /></Link>
        <div className="auth-intro">
          <h1>Welcome back</h1>
          <p>Sign in to your account to continue</p>
        </div>
        <div className="auth-panel">
          {error && <div className="auth-error">{error}</div>}

          <form onSubmit={handleSubmit} className="auth-form">
            <div className="form-field">
              <label htmlFor="login-email">Email</label>
              <div className="input-with-icon"><Mail size={18} /><input id="login-email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="you@example.com" autoComplete="email" required /></div>
            </div>
            <div className="form-field">
              <label htmlFor="login-password">Password</label>
              <div className="input-with-icon"><Lock size={18} /><input id="login-password" type={showPassword ? 'text' : 'password'} value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Enter your password" autoComplete="current-password" required /><button className="password-toggle" type="button" onClick={() => setShowPassword((visible) => !visible)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={18} /> : <Eye size={18} />}</button></div>
            </div>
            <button type="submit" className="primary-button" disabled={loading}>
              {loading ? <><Loader2 size={16} className="animate-spin" /> Signing in...</> : <>Sign In <ArrowRight size={16} /></>}
            </button>
          </form>

          <div style={{ textAlign: 'center', marginTop: '24px' }}>
            <span>Don&apos;t have an account? </span><Link href="/register" className="auth-link">Sign up</Link>
          </div>
        </div>
      </div>
    </div>
  );
}
