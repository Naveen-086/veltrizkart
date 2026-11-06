'use client';

import { useEffect, useState } from 'react';
import { Check, X } from 'lucide-react';
import { api } from '@/lib/api';
import type { Review } from '@/types';
import { formatDate } from '@/lib/format';

type PendingReview = {
  id: number;
  productId: number;
  productName: string;
  review: Review;
};

export default function AdminReviewsPage() {
  const [reviews, setReviews] = useState<PendingReview[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [workingId, setWorkingId] = useState<number | null>(null);

  const loadReviews = async () => {
    setLoading(true);
    setError('');
    try {
      const response = await api.admin.getPendingReviews();
      setReviews(response.data);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not load pending reviews.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadReviews();
  }, []);

  const moderate = async (id: number, action: 'approve' | 'reject') => {
    setWorkingId(id);
    setError('');
    try {
      await api.admin.moderateReview(String(id), action);
      setReviews(current => current.filter(review => review.id !== id));
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not update review status.');
    } finally {
      setWorkingId(null);
    }
  };

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div><h1>Product Reviews</h1><p>Approve reviews before they are visible to customers.</p></div>
      </div>
      {error && <p className="auth-error" role="alert">{error}</p>}
      {loading ? <div className="skeleton-card" style={{ height: 280 }} /> : reviews.length === 0 ? (
        <div className="empty-state"><p>No reviews are waiting for approval.</p></div>
      ) : (
        <div className="admin-card">
          <div className="admin-table-wrap">
            <table className="admin-table">
              <thead><tr><th>Product</th><th>Customer</th><th>Rating</th><th>Comment</th><th>Submitted</th><th>Actions</th></tr></thead>
              <tbody>
                {reviews.map(({ id, productName, review }) => (
                  <tr key={id}>
                    <td>{productName}</td>
                    <td>{review.userName}</td>
                    <td>{review.rating}/5</td>
                    <td style={{ whiteSpace: 'pre-wrap', minWidth: 220 }}>{review.comment}</td>
                    <td>{formatDate(review.createdAt)}</td>
                    <td>
                      <div style={{ display: 'flex', gap: 8 }}>
                        <button className="primary-button" onClick={() => void moderate(id, 'approve')} disabled={workingId === id}>
                          <Check size={15} /> Approve
                        </button>
                        <button className="secondary-button" onClick={() => void moderate(id, 'reject')} disabled={workingId === id}>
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
    </div>
  );
}
