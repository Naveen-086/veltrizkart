'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { CheckCircle, Clock3, XCircle } from 'lucide-react';
import { api } from '@/lib/api';
import { logout } from '@/store/appSlice';
import { useAppDispatch, useAppSelector } from '@/store/hooks';

type Application = {
  id: number;
  applicantName: string;
  businessName: string;
  serviceAddress: string;
  serviceCity: string;
  serviceState: string;
  status: string;
  createdAt: string;
};

export default function CourierApplicationStatusPage() {
  const dispatch = useAppDispatch();
  const router = useRouter();
  const user = useAppSelector(state => state.app.auth.user);
  const [application, setApplication] = useState<Application | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    api.courier.application()
      .then(response => setApplication(response.data))
      .catch(requestError => setError(requestError instanceof Error ? requestError.message : 'Could not load your application status.'))
      .finally(() => setLoading(false));
  }, []);

  const statusIcon = application?.status === 'APPROVED'
    ? <CheckCircle size={30} />
    : application?.status === 'REJECTED'
      ? <XCircle size={30} />
      : <Clock3 size={30} />;

  const refreshPartnerAccess = async () => {
    await api.auth.signOut();
    dispatch(logout());
    router.replace('/courier/login');
  };

  return (
    <main className="admin-content">
      <div className="admin-page-header"><div><h1>Courier application</h1><p>Your partner account is separate from customer accounts.</p></div></div>
      {loading ? <div className="skeleton-card" style={{ height: 180 }} /> : error ? (
        <p className="auth-error" role="alert">{error}</p>
      ) : application ? (
        <section className="admin-card" style={{ padding: 24 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>{statusIcon}<h2 style={{ margin: 0 }}>{application.status}</h2></div>
          <p><strong>Applicant:</strong> {application.applicantName}</p>
          <p><strong>Business / partner:</strong> {application.businessName}</p>
          <p><strong>Service location:</strong> {application.serviceAddress}, {application.serviceCity}, {application.serviceState}</p>
          <p><strong>Submitted:</strong> {new Date(application.createdAt).toLocaleDateString('en-IN')}</p>
          {application.status === 'PENDING' && <p>Our admin team is reviewing your application. Courier dashboard access will be enabled after approval.</p>}
          {application.status === 'APPROVED' && (user?.role === 'COURIER_PARTNER'
            ? <Link href="/courier/dashboard" className="primary-button">Open courier dashboard</Link>
            : <div><p>Your partner access has been approved. Sign in again to activate your courier dashboard permissions.</p><button className="primary-button" onClick={() => void refreshPartnerAccess()}>Sign in to the partner dashboard</button></div>)}
          {application.status === 'REJECTED' && <p>Your application was not approved. Please contact VeltrizKart support for assistance.</p>}
        </section>
      ) : null}
    </main>
  );
}
