'use client';

import { useCallback, useEffect, useState } from 'react';
import { DollarSign, Clock, CheckCircle2, RefreshCw } from 'lucide-react';
import { api } from '@/lib/api';
import { formatPrice, formatDate } from '@/lib/format';
import { useAppFeedback } from '@/lib/app-feedback';

export default function AdminSettlementsPage() {
  const feedback = useAppFeedback();
  const [sellers, setSellers] = useState<any[]>([]);
  const [settlements, setSettlements] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [refreshing, setRefreshing] = useState(false);
  const [submittingSellerId, setSubmittingSellerId] = useState<string | null>(null);
  const [refreshingSettlementId, setRefreshingSettlementId] = useState<string | null>(null);

  const loadData = useCallback(async (showLoading = false) => {
    if (showLoading) setLoading(true);
    setLoadError('');
    try {
      const [sellersRes, settlementsRes] = await Promise.all([
        api.admin.getSellerEarnings(),
        api.admin.getSettlements()
      ]);
      setSellers(sellersRes.data);
      setSettlements(settlementsRes.data);
    } catch (err) {
      setLoadError(err instanceof Error ? err.message : 'Could not load seller payout information.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    void loadData(true);
    const refreshWhenVisible = () => {
      if (document.visibilityState === 'visible') {
        setRefreshing(true);
        void loadData();
      }
    };
    const interval = window.setInterval(refreshWhenVisible, 15_000);
    window.addEventListener('focus', refreshWhenVisible);
    document.addEventListener('visibilitychange', refreshWhenVisible);
    return () => {
      window.clearInterval(interval);
      window.removeEventListener('focus', refreshWhenVisible);
      document.removeEventListener('visibilitychange', refreshWhenVisible);
    };
  }, [loadData]);

  const handleRefreshData = () => {
    setRefreshing(true);
    void loadData();
  };

  const handleSettle = async (sellerId: string) => {
    const defaultNote = `Seller payout for ready-for-pickup orders as of ${new Date().toLocaleDateString()}`;
    const finalNote = await feedback.prompt('Add a reference for this payout.', defaultNote, 'Start Cashfree payout', 'Payout reference or note');
    if (finalNote !== null) {
      try {
        setSubmittingSellerId(sellerId);
        const response = await api.admin.createSettlement(sellerId, finalNote);
        const succeeded = response.data.filter(settlement => settlement.payoutStatus === 'SUCCESS').length;
        const failed = response.data.filter(settlement => settlement.payoutStatus === 'FAILED');
        const processing = response.data.filter(settlement => settlement.payoutStatus === 'PROCESSING').length;
        if (failed.length > 0) {
          feedback.error(
            `${failed.length} of ${response.data.length} order payouts failed`,
            failed.map(settlement => `Order #${settlement.orderId}: ${settlement.failureReason || 'Cashfree rejected the transfer.'}`).join('\n')
          );
        } else if (processing > 0) {
          feedback.success(`${response.data.length} separate order payouts started; ${processing} are awaiting Cashfree confirmation.`);
        } else {
          feedback.success(`Cashfree confirmed ${succeeded} separate order payout${succeeded === 1 ? '' : 's'}.`);
        }
        await loadData();
      } catch (error) {
        feedback.error('Could not record settlement', error instanceof Error ? error.message : 'Please try again.');
      } finally {
        setSubmittingSellerId(null);
      }
    }
  };

  const handleRefresh = async (settlementId: string) => {
    setRefreshingSettlementId(settlementId);
    try {
      await api.admin.refreshSettlement(settlementId);
      await loadData();
    } catch (error) {
      feedback.error('Could not refresh payout status', error instanceof Error ? error.message : 'Please try again.');
    } finally {
      setRefreshingSettlementId(null);
    }
  };

  const renderStatus = (status: string) => {
    if (status === 'SUCCESS') {
      return <span style={{ color: 'var(--fk-blue)', fontWeight: 600 }}><CheckCircle2 size={15} /> Paid</span>;
    }
    if (status === 'FAILED') {
      return <span style={{ color: '#dc2626', fontWeight: 600 }}>Failed</span>;
    }
    if (status === 'MANUAL_RECORDED') {
      return <span style={{ color: '#6b7280' }}>Previously recorded</span>;
    }
    return <span style={{ color: '#d97706', fontWeight: 600 }}><Clock size={15} /> Processing</span>;
  };

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div>
          <h1>Settlements</h1>
          <p>Manage payouts to sellers</p>
        </div>
        <button className="secondary-button" onClick={handleRefreshData} disabled={refreshing}>
          <RefreshCw size={15} className={refreshing ? 'animate-spin' : ''} />
          {refreshing ? 'Refreshing...' : 'Refresh payout eligibility'}
        </button>
      </div>
      
      {loading ? (
        <div className="skeleton-card" style={{ height: 300 }} />
      ) : loadError ? (
        <div className="empty-state">
          <p role="alert">{loadError}</p>
          <button className="primary-button" onClick={() => void loadData(true)}>Try again</button>
        </div>
      ) : (
        <>
          <div className="admin-card" style={{ marginBottom: '24px' }}>
            <div className="admin-card-header">
              <h3>Pending Payouts</h3>
            </div>
            <p className="muted" style={{ padding: '0 20px 12px', margin: 0 }}>
              Admin payouts go to sellers only, for paid orders marked ready for pickup. Sellers receive the order total minus the platform fee and pay the delivery fee directly to the courier at pickup.
            </p>
            <div className="admin-table-wrap">
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>Seller</th>
                    <th>Gross Revenue</th>
                    <th>Platform Fee</th>
                    <th>Settled</th>
                    <th>Pending Payout</th>
                    <th>Pending by Order (gross / platform fee / seller-paid courier fee / seller payout)</th>
                    <th>Unsettled Items</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {sellers.map(s => (
                    <tr key={s.sellerId}>
                      <td><strong>{s.shopName}</strong></td>
                      <td>{formatPrice(s.grossRevenue)}</td>
                      <td>{formatPrice(s.commissionAmount)}</td>
                      <td style={{ color: 'var(--fk-blue)' }}>{formatPrice(s.settledAmount)}</td>
                      <td><strong style={{ color: s.pendingAmount > 0 ? '#d97706' : 'inherit' }}>{formatPrice(s.pendingAmount)}</strong></td>
                      <td>
                        {s.pendingOrders?.length ? (
                          <div style={{ display: 'grid', gap: 4, minWidth: 150 }}>
                            {s.pendingOrders.map((order: { orderId: number; grossAmount: number; commissionAmount: number; courierPayoutAmount: number; netAmount: number }) => (
                              <span key={order.orderId}>
                                <strong>Order #{order.orderId}</strong><br />
                                {formatPrice(order.grossAmount)} / {formatPrice(order.commissionAmount)} / {formatPrice(order.courierPayoutAmount)} / {formatPrice(order.netAmount)}
                              </span>
                            ))}
                          </div>
                        ) : s.pendingAmount > 0 ? (
                          <span style={{ color: '#b45309' }}>Per-order details unavailable; restart backend</span>
                        ) : '—'}
                      </td>
                      <td>{s.unsettledItems}</td>
                      <td>
                        {s.pendingAmount > 0 ? (
                          <button onClick={() => handleSettle(s.sellerId)} disabled={submittingSellerId === String(s.sellerId)} style={{ padding: '6px 12px', background: 'var(--fk-blue)', color: 'white', border: 'none', borderRadius: '2px', cursor: 'pointer', fontSize: '13px' }}>
                            {submittingSellerId === String(s.sellerId) ? 'Starting...' : 'Pay with Cashfree'}
                          </button>
                        ) : (
                          <span title="Payouts require successful payment and the seller marking the order ready for pickup." style={{ color: '#6b7280', fontSize: '13px' }}>
                            <CheckCircle2 size={16} style={{ verticalAlign: 'middle' }} /> No eligible payout yet
                          </span>
                        )}
                      </td>
                    </tr>
                  ))}
                  {sellers.length === 0 && (
                    <tr>
                      <td colSpan={8} style={{ textAlign: 'center', padding: 24, color: '#6b7280' }}>
                        No seller payout records are available yet.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>

          <div className="admin-card">
            <div className="admin-card-header">
              <h3>Settlement History</h3>
            </div>
            <div className="admin-table-wrap">
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Seller</th>
                    <th>Gross Amount</th>
                    <th>Platform Fee</th>
                    <th>Seller-paid Courier Fee</th>
                    <th>Net Payout</th>
                    <th>Direct Payment</th>
                    <th>Note</th>
                    <th>Settled By</th>
                    <th>Status</th>
                    <th>Transfer</th>
                  </tr>
                </thead>
                <tbody>
                  {settlements.map(s => (
                    <tr key={s.id}>
                      <td>{formatDate(s.settledAt)}</td>
                      <td><strong>{s.shopName}</strong></td>
                      <td>{formatPrice(s.grossAmount)}</td>
                      <td>{formatPrice(s.commissionAmount)}</td>
                      <td>{formatPrice(s.courierPayoutAmount)}</td>
                      <td style={{
                        color: s.payoutStatus === 'SUCCESS' ? 'var(--fk-blue)' : s.payoutStatus === 'FAILED' ? '#dc2626' : '#6b7280',
                        fontWeight: 600,
                      }}>{formatPrice(s.netAmount)}</td>
                      <td>{Number(s.courierPayoutAmount) > 0
                        ? (s.courierPayoutStatus === 'PAID_DIRECTLY_BY_SELLER' ? 'Confirmed at pickup' : 'Paid by seller at pickup')
                        : 'No fee set'}</td>
                      <td>{s.orderId ? <>Order #{s.orderId}<br /></> : null}{s.note}</td>
                      <td style={{ fontSize: '12px', color: '#6b7280' }}>{s.settledByName}</td>
                      <td>
                        {renderStatus(s.payoutStatus)}
                        {s.failureReason && <div style={{ color: '#b91c1c', fontSize: 12, marginTop: 4 }}>{s.failureReason}</div>}
                      </td>
                      <td>
                        <div style={{ fontSize: 12, wordBreak: 'break-word' }}>
                          {s.providerTransferId || s.transferId}
                        </div>
                        {s.transferUtr && <div style={{ fontSize: 12 }}>UTR: {s.transferUtr}</div>}
                        {s.payoutStatus === 'PROCESSING' && (
                          <button
                            onClick={() => handleRefresh(String(s.id))}
                            disabled={refreshingSettlementId === String(s.id)}
                            style={{ padding: '5px 8px', border: '1px solid #d1d5db', background: 'white', borderRadius: 4, cursor: 'pointer', fontSize: 12 }}
                          >
                            <RefreshCw size={13} style={{ verticalAlign: 'middle', marginRight: 4 }} />
                            {refreshingSettlementId === String(s.id) ? 'Checking...' : 'Check status / retry'}
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                  {settlements.length === 0 && (
                    <tr>
                      <td colSpan={11} style={{ textAlign: 'center', padding: '32px' }}>
                        <DollarSign size={24} style={{ opacity: 0.2, marginBottom: '8px' }} />
                        <p style={{ color: '#6b7280' }}>No settlements recorded yet.</p>
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
