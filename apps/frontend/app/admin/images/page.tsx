'use client';

import { useEffect, useState } from 'react';
import { Check, X, Clock } from 'lucide-react';
import { api } from '@/lib/api';
import type { PendingProductImage } from '@/types';
import { formatDate } from '@/lib/format';
import { useAppFeedback } from '@/lib/app-feedback';

export default function AdminImagesPage() {
  const feedback = useAppFeedback();
  const [images, setImages] = useState<PendingProductImage[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    loadImages();
  }, []);

  const loadImages = async () => {
    setLoading(true);
    setLoadError('');
    try {
      const res = await api.admin.getPendingImages();
      setImages(res.data);
    } catch (err) {
      setLoadError(err instanceof Error ? err.message : 'Could not load pending images.');
    } finally {
      setLoading(false);
    }
  };

  const handleApprove = async (id: string, originalUrl: string) => {
    if (!await feedback.confirm('Approve this image for public display?', 'Approve image')) return;
    try {
      await api.admin.approveImage(id, originalUrl);
      feedback.success('Image approved');
      loadImages();
    } catch (error) {
      feedback.error('Could not approve image', error instanceof Error ? error.message : 'Please try again.');
    }
  };

  const handleReject = async (id: string) => {
    const reason = await feedback.prompt('Tell the seller why this image is being rejected.', '', 'Reject image', 'Rejection reason');
    if (reason?.trim()) {
      try {
        await api.admin.rejectImage(id, reason.trim());
        feedback.success('Image rejected');
        loadImages();
      } catch (error) {
        feedback.error('Could not reject image', error instanceof Error ? error.message : 'Please try again.');
      }
    }
  };

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div>
          <h1>Image Approvals</h1>
          <p>Review product images uploaded by sellers</p>
        </div>
      </div>
      
      {loading ? (
        <div className="skeleton-card" style={{ height: 300 }} />
      ) : loadError ? (
        <div className="empty-state">
          <p>{loadError}</p>
          <button className="primary-button" onClick={loadImages}>Try again</button>
        </div>
      ) : images.length === 0 ? (
        <div className="empty-state">
          <Clock size={22} />
          <p>No pending images.</p>
        </div>
      ) : (
        <div className="admin-grid">
          {images.map(img => (
            <div key={img.id} className="admin-card" style={{ padding: '16px', display: 'flex', flexDirection: 'column', gap: '12px' }}>
              <img src={img.originalUrl} alt="Product" style={{ width: '100%', height: '200px', objectFit: 'contain', background: '#f9fafb', borderRadius: '8px' }} />
              <div>
                <strong style={{ display: 'block', fontSize: '14px' }}>{img.productName || `Product #${img.productId}`}</strong>
                <span style={{ display: 'block', fontSize: '13px', color: '#374151', marginTop: 4 }}>
                  Seller: <strong>{img.sellerName || 'Unknown seller'}</strong>
                </span>
                {img.sellerContact && <span style={{ display: 'block', fontSize: '12px', color: '#6b7280' }}>Contact: {img.sellerContact}</span>}
                {img.sellerEmail && <span style={{ display: 'block', fontSize: '12px', color: '#6b7280' }}>Email: {img.sellerEmail}</span>}
                <span style={{ display: 'block', fontSize: '12px', color: '#6b7280' }}>Product ID: {img.productId}</span>
                <span style={{ fontSize: '12px', color: '#6b7280' }}>Submitted: {formatDate(img.createdAt)}</span>
              </div>
              <div style={{ display: 'flex', gap: '8px' }}>
                <button onClick={() => handleApprove(img.id, img.originalUrl)} style={{ flex: 1, padding: '8px', background: 'var(--fk-blue-light)', color: 'var(--fk-blue)', border: 'none', borderRadius: '4px', cursor: 'pointer', fontWeight: 500, display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '4px' }}>
                  <Check size={16} /> Approve
                </button>
                <button onClick={() => handleReject(img.id)} style={{ flex: 1, padding: '8px', background: '#fef2f2', color: '#dc2626', border: 'none', borderRadius: '4px', cursor: 'pointer', fontWeight: 500, display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '4px' }}>
                  <X size={16} /> Reject
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
