'use client';

import { useEffect, useState } from 'react';
import { Check, ShieldOff, ShieldCheck, X } from 'lucide-react';
import { api } from '@/lib/api';

type CourierApplication = {
  id: number;
  applicantName: string;
  email: string;
  businessName: string;
  contactName: string;
  phone: string;
  serviceAddress: string;
  serviceCity: string;
  serviceState: string;
  latitude: number | null;
  longitude: number | null;
  status: string;
  createdAt: string;
};

type ApprovedCourierPartner = Omit<CourierApplication, 'status'> & {
  active: boolean;
  available: boolean;
};

export default function AdminCouriersPage() {
  const [applications, setApplications] = useState<CourierApplication[]>([]);
  const [partners, setPartners] = useState<ApprovedCourierPartner[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [workingId, setWorkingId] = useState<number | null>(null);

  const loadCourierData = async () => {
    setLoading(true);
    setError('');
    try {
      const [applicationsResponse, partnersResponse] = await Promise.all([
        api.admin.getCourierApplications(),
        api.admin.getApprovedCourierPartners(),
      ]);
      setApplications(applicationsResponse.data);
      setPartners(partnersResponse.data);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not load courier applications.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadCourierData();
  }, []);

  const review = async (id: number, action: 'approve' | 'reject') => {
    setWorkingId(id);
    setError('');
    try {
      await api.admin.reviewCourierApplication(id, action);
      await loadCourierData();
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not update this application.');
    } finally {
      setWorkingId(null);
    }
  };

  const togglePartner = async (partner: ApprovedCourierPartner) => {
    setWorkingId(partner.id);
    setError('');
    try {
      const response = await api.admin.setCourierPartnerActive(partner.id, !partner.active);
      setPartners(current => current.map(item => item.id === partner.id
        ? { ...item, active: response.data.active, available: response.data.available }
        : item));
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not update this courier partner.');
    } finally {
      setWorkingId(null);
    }
  };

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div><h1>Courier Partners</h1><p>Review applications and manage approved courier partner access.</p></div>
      </div>
      {error && <p className="auth-error" role="alert">{error}</p>}
      <section>
        <h2>Approved courier partners ({partners.length})</h2>
        {loading ? <div className="skeleton-card" style={{ height: 220 }} /> : partners.length === 0 ? (
          <div className="empty-state"><p>No approved courier partners yet.</p></div>
        ) : (
          <div className="admin-card">
            <div className="admin-table-wrap">
              <table className="admin-table">
                <thead><tr><th>Partner</th><th>Business</th><th>Contact</th><th>Service location</th><th>Status</th><th>Action</th></tr></thead>
                <tbody>
                  {partners.map(partner => (
                    <tr key={partner.id}>
                      <td>{partner.applicantName}<br /><small>{partner.email}</small></td>
                      <td>{partner.businessName}</td>
                      <td>{partner.contactName}<br />{partner.phone}</td>
                      <td>{partner.serviceAddress}<br /><strong>{partner.serviceCity}, {partner.serviceState}</strong><br />
                        {partner.latitude != null && partner.longitude != null
                          ? <small>{partner.latitude.toFixed(5)}, {partner.longitude.toFixed(5)}</small>
                          : <small>GPS location not provided</small>}
                      </td>
                      <td>{partner.active ? 'Enabled' : 'Disabled'} · {partner.available ? 'Online' : 'Offline'}</td>
                      <td>
                        <button
                          className={partner.active ? 'secondary-button' : 'primary-button'}
                          onClick={() => void togglePartner(partner)}
                          disabled={workingId === partner.id}
                        >
                          {partner.active ? <><ShieldOff size={15} /> Disable</> : <><ShieldCheck size={15} /> Enable</>}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </section>

      <section style={{ marginTop: 32 }}>
        <h2>Pending applications ({applications.length})</h2>
        {loading ? <div className="skeleton-card" style={{ height: 220 }} /> : applications.length === 0 ? (
          <div className="empty-state"><p>No courier applications are waiting for review.</p></div>
        ) : (
          <div className="admin-card">
            <div className="admin-table-wrap">
              <table className="admin-table">
                <thead><tr><th>Applicant</th><th>Business</th><th>Contact</th><th>Service location</th><th>Applied</th><th>Actions</th></tr></thead>
                <tbody>
                  {applications.map(application => (
                    <tr key={application.id}>
                      <td>{application.applicantName}<br /><small>{application.email}</small></td>
                      <td>{application.businessName}</td>
                      <td>{application.contactName}<br />{application.phone}</td>
                      <td>{application.serviceAddress}<br /><strong>{application.serviceCity}, {application.serviceState}</strong><br />
                        {application.latitude != null && application.longitude != null
                          ? <small>{application.latitude.toFixed(5)}, {application.longitude.toFixed(5)}</small>
                          : <small>GPS location not provided</small>}
                      </td>
                      <td>{new Date(application.createdAt).toLocaleDateString('en-IN')}</td>
                      <td>
                        <div style={{ display: 'flex', gap: 8 }}>
                          <button className="primary-button" onClick={() => void review(application.id, 'approve')} disabled={workingId === application.id}>
                            <Check size={15} /> Approve
                          </button>
                          <button className="secondary-button" onClick={() => void review(application.id, 'reject')} disabled={workingId === application.id}>
                            <X size={15} /> Reject
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
