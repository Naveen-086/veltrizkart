'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { api } from '@/lib/api';

export default function ActivateAccountPage() {
  const [message, setMessage] = useState('Loading activation link...');
  const [token, setToken] = useState<string | null>(null);
  const [activated, setActivated] = useState(false);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const activationToken = new URLSearchParams(window.location.search).get('token');
    if (!activationToken) {
      setMessage('This activation link is invalid or has expired.');
      return;
    }
    setToken(activationToken);
    setMessage('Press the button below to activate your account.');
  }, []);

  const activateAccount = async () => {
    if (!token || loading) return;
    setLoading(true);
    try {
      const response = await api.auth.activate(token);
      setMessage(response.data.message);
      setActivated(true);
    } catch (error: unknown) {
      setMessage(error instanceof Error ? error.message : 'Account activation failed. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-shell">
        <Link className="auth-brand" href="/" aria-label="VeltrizKart home">
          <img className="brand-logo" src="/veltrizkart-logo-main-removebg-preview.png" alt="VeltrizKart" />
        </Link>
        <div className="auth-intro">
          <h1>{activated ? 'Account activated' : 'Account activation'}</h1>
          <p>{message}</p>
        </div>
        {!activated && token && (
          <div className="auth-panel">
            <button type="button" className="primary-button" onClick={activateAccount} disabled={loading}>
              {loading ? 'Activating...' : 'Activate Account'}
            </button>
          </div>
        )}
        {activated && (
          <div className="auth-panel">
            <Link href="/login" className="primary-button">Continue to Sign In</Link>
          </div>
        )}
      </div>
    </div>
  );
}
