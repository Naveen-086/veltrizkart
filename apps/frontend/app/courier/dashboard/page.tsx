'use client';

import { useEffect, useState } from 'react';
import { MapPin, PackageCheck, Truck } from 'lucide-react';
import { api } from '@/lib/api';
import { formatDateTime, formatOrderStatus } from '@/lib/format';

type Delivery = {
  assignmentId: number;
  orderId: number;
  orderStatus: string;
  sellerName: string;
  sellerContactName: string;
  sellerEmail: string;
  pickupAddress: string;
  pickupPhone: string;
  customerName: string;
  customerEmail: string;
  deliveryAddress: string;
  customerPhone: string;
  products: string[];
  assignedAt: string;
  deliveryPayoutAmount: number | null;
  sellerPayoutStatus: string;
  courierPayoutStatus: string;
  canConfirmCourierPayment: boolean;
  courierPaymentConfirmed: boolean;
  canPickup: boolean;
  pickupConfirmed: boolean;
  pickedUpAt: string | null;
  canMarkOutForDelivery: boolean;
  outForDeliveryAt: string | null;
  canDeliver: boolean;
  deliveryConfirmed: boolean;
  deliveredAt: string | null;
  deliveryPhotoUrl: string | null;
};

type DeliveryFilter = 'all' | 'active' | 'delivered';

export default function CourierDashboardPage() {
  const [deliveries, setDeliveries] = useState<Delivery[]>([]);
  const [serviceAddress, setServiceAddress] = useState('');
  const [deliveryFilter, setDeliveryFilter] = useState<DeliveryFilter>('all');
  const [available, setAvailable] = useState(true);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [courierPaymentSaving, setCourierPaymentSaving] = useState<number | null>(null);
  const [pickupSaving, setPickupSaving] = useState<number | null>(null);
  const [outForDeliverySaving, setOutForDeliverySaving] = useState<number | null>(null);
  const [deliverySaving, setDeliverySaving] = useState<number | null>(null);
  const [deliveryOtps, setDeliveryOtps] = useState<Record<number, string>>({});
  const [deliveryPhotos, setDeliveryPhotos] = useState<Record<number, File | null>>({});
  const [deliveryErrors, setDeliveryErrors] = useState<Record<number, string>>({});
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    const refreshDeliveries = async () => {
      try {
        const deliveryResponse = await api.courier.getDeliveries();
        if (active) {
          setDeliveries(deliveryResponse.data);
          setError('');
        }
      } catch (requestError) {
        if (active) {
          setError(requestError instanceof Error ? requestError.message : 'Could not refresh courier deliveries.');
        }
      }
    };
    const loadDashboard = async () => {
      try {
        const [deliveryResponse, availabilityResponse, profileResponse] = await Promise.all([
          api.courier.getDeliveries(),
          api.courier.getAvailability(),
          api.courier.profile(),
        ]);
        if (!active) return;
        setDeliveries(deliveryResponse.data);
        setAvailable(availabilityResponse.data.available);
        const profile = profileResponse.data;
        setServiceAddress([profile.serviceAddress, profile.serviceCity, profile.serviceState]
          .filter(Boolean).join(', '));
        setError('');
      } catch (requestError) {
        if (active) {
          setError(requestError instanceof Error ? requestError.message : 'Could not load courier deliveries.');
        }
      } finally {
        if (active) setLoading(false);
      }
    };
    void loadDashboard();
    const intervalId = window.setInterval(() => void refreshDeliveries(), 15000);
    return () => {
      active = false;
      window.clearInterval(intervalId);
    };
  }, []);

  const toggleAvailability = async () => {
    setSaving(true);
    setError('');
    try {
      const response = await api.courier.setAvailability(!available);
      setAvailable(response.data.available);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not update availability.');
    } finally {
      setSaving(false);
    }
  };

  const confirmPickup = async (assignmentId: number) => {
    setPickupSaving(assignmentId);
    setError('');
    try {
      await api.courier.confirmPickup(assignmentId);
      const response = await api.courier.getDeliveries();
      setDeliveries(response.data);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not confirm order pickup.');
    } finally {
      setPickupSaving(null);
    }
  };

  const confirmCourierPayment = async (assignmentId: number) => {
    setCourierPaymentSaving(assignmentId);
    setError('');
    try {
      await api.courier.confirmCourierPayment(assignmentId);
      const response = await api.courier.getDeliveries();
      setDeliveries(response.data);
    } catch (requestError) {
      setError(requestError instanceof Error
        ? requestError.message
        : 'Could not confirm receipt of the seller courier payment.');
    } finally {
      setCourierPaymentSaving(null);
    }
  };

  const confirmDelivery = async (assignmentId: number) => {
    const otp = deliveryOtps[assignmentId] ?? '';
    const photo = deliveryPhotos[assignmentId];
    if (!/^\d{6}$/.test(otp) || !photo) {
      setDeliveryErrors(current => ({
        ...current,
        [assignmentId]: 'Enter the customer 6-digit OTP and attach a photo of the opened product.',
      }));
      return;
    }
    setDeliveryErrors(current => ({ ...current, [assignmentId]: '' }));
    setDeliverySaving(assignmentId);
    setError('');
    try {
      await api.courier.confirmDelivery(assignmentId, otp, photo);
      const response = await api.courier.getDeliveries();
      setDeliveries(response.data);
      setDeliveryOtps(current => ({ ...current, [assignmentId]: '' }));
      setDeliveryPhotos(current => ({ ...current, [assignmentId]: null }));
      setDeliveryErrors(current => ({ ...current, [assignmentId]: '' }));
    } catch (requestError) {
      setDeliveryErrors(current => ({
        ...current,
        [assignmentId]: requestError instanceof Error ? requestError.message : 'Could not confirm delivery.',
      }));
    } finally {
      setDeliverySaving(null);
    }
  };

  const markOutForDelivery = async (assignmentId: number) => {
    setOutForDeliverySaving(assignmentId);
    setError('');
    try {
      await api.courier.markOutForDelivery(assignmentId);
      const response = await api.courier.getDeliveries();
      setDeliveries(response.data);
    } catch (requestError) {
      try {
        const response = await api.courier.getDeliveries();
        setDeliveries(response.data);
      } catch {
        // Keep the original transition error when refreshing deliveries also fails.
      }
      setError(requestError instanceof Error ? requestError.message : 'Could not mark order out for delivery.');
    } finally {
      setOutForDeliverySaving(null);
    }
  };

  const completedDeliveries = deliveries.filter(delivery => delivery.deliveryConfirmed).length;
  const activeDeliveries = deliveries.filter(delivery => !delivery.deliveryConfirmed
    && !['DELIVERED', 'CANCELLED', 'REFUNDED'].includes(delivery.orderStatus)).length;
  const actionableDeliveries = deliveries.filter(delivery => !delivery.deliveryConfirmed
    && !['DELIVERED', 'CANCELLED', 'REFUNDED'].includes(delivery.orderStatus));
  const visibleDeliveries = deliveries.filter(delivery => {
    if (deliveryFilter === 'delivered') return delivery.deliveryConfirmed;
    if (deliveryFilter === 'active') {
      return !delivery.deliveryConfirmed && !['CANCELLED', 'REFUNDED'].includes(delivery.orderStatus);
    }
    return true;
  });
  const paidCourierFees = deliveries
    .filter(delivery => delivery.courierPaymentConfirmed)
    .reduce((total, delivery) => total + Number(delivery.deliveryPayoutAmount ?? 0), 0);
  const pendingCourierFees = deliveries
    .filter(delivery => !delivery.courierPaymentConfirmed && Number(delivery.deliveryPayoutAmount ?? 0) > 0)
    .reduce((total, delivery) => total + Number(delivery.deliveryPayoutAmount ?? 0), 0);
  const trackingStages = (delivery: Delivery) => [
    { label: 'Assigned', time: delivery.assignedAt },
    { label: 'Picked up', time: delivery.pickedUpAt },
    { label: 'Out for delivery', time: delivery.outForDeliveryAt },
    { label: 'Delivered', time: delivery.deliveredAt },
  ];

  return (
    <div className="admin-content">
      <div className="admin-page-header">
        <div><h1>Courier Dashboard</h1><p>Manage your delivery availability and assigned pickups.</p></div>
        <button className="primary-button" onClick={() => void toggleAvailability()} disabled={saving}>
          {saving ? 'Updating...' : available ? 'Go offline' : 'Go available'}
        </button>
      </div>
      <p className="muted">Dispatch status: {available ? 'Available for new assignments' : 'Not available for new assignments'}</p>
      {error && <p className="auth-error" role="alert">{error}</p>}
      {loading ? <div className="skeleton-card" style={{ height: 240 }} /> : (
        <>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 16, margin: '20px 0' }}>
            <section className="admin-card" style={{ padding: 20 }}><Truck size={20} /><p className="muted">Active assignments</p><h2>{activeDeliveries}</h2></section>
            <section className="admin-card" style={{ padding: 20 }}><PackageCheck size={20} /><p className="muted">Completed deliveries</p><h2>{completedDeliveries}</h2></section>
            <section className="admin-card" style={{ padding: 20 }}><MapPin size={20} /><p className="muted">Dispatch availability</p><h2>{available ? 'Online' : 'Offline'}</h2></section>
            <section className="admin-card" style={{ padding: 20 }}><p className="muted">Courier fees paid to you</p><h2>₹{paidCourierFees.toFixed(2)}</h2></section>
            <section className="admin-card" style={{ padding: 20 }}><p className="muted">Courier fees awaiting payment</p><h2>₹{pendingCourierFees.toFixed(2)}</h2></section>
          </div>
          <section className="admin-card" style={{ padding: 20, marginBottom: 16 }}>
            <h2 style={{ marginTop: 0 }}>Your saved current address</h2>
            <p style={{ marginBottom: 0 }}>{serviceAddress || 'Add your service address in Profile.'}</p>
            <p className="muted" style={{ marginBottom: 0 }}>This is your saved base address. Live GPS tracking is not enabled.</p>
          </section>
          {deliveries.length === 0 ? (
            <div className="empty-state"><p>No deliveries have been assigned yet. Keep availability on to receive nearby delivery assignments.</p></div>
          ) : (
            <>
              <section className="admin-card" style={{ padding: 20, marginBottom: 20 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
                  <div>
                    <h2 style={{ margin: 0 }}>Delivery and settlement tracking</h2>
                    <p className="muted">Seller settlement status is shown for each assigned order. Courier fees are paid directly by the seller.</p>
                  </div>
                  <label>
                    Show
                    <select className="admin-input" value={deliveryFilter}
                      onChange={event => setDeliveryFilter(event.target.value as DeliveryFilter)}>
                      <option value="all">All deliveries</option>
                      <option value="active">Active deliveries</option>
                      <option value="delivered">Delivered history</option>
                    </select>
                  </label>
                </div>
                <div style={{ overflowX: 'auto', marginTop: 16 }}>
                  <table style={{ width: '100%', minWidth: 1050, borderCollapse: 'collapse', textAlign: 'left' }}>
                    <thead>
                      <tr>
                        {['Order', 'Courier current address', 'Pickup address', 'Delivery address', 'Tracking history', 'Courier fee', 'Seller payout'].map(heading => (
                          <th key={heading} style={{ padding: '12px 10px', borderBottom: '1px solid #e5e7eb', verticalAlign: 'top' }}>{heading}</th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {visibleDeliveries.map(delivery => (
                        <tr key={delivery.assignmentId}>
                          <td style={{ padding: 10, borderBottom: '1px solid #e5e7eb', verticalAlign: 'top' }}>
                            <strong>#{delivery.orderId}</strong>
                            <div>{delivery.deliveryConfirmed ? 'Delivered' : formatOrderStatus(delivery.orderStatus)}</div>
                          </td>
                          <td style={{ padding: 10, borderBottom: '1px solid #e5e7eb', verticalAlign: 'top' }}>{serviceAddress || 'Not set'}</td>
                          <td style={{ padding: 10, borderBottom: '1px solid #e5e7eb', verticalAlign: 'top' }}>
                            <strong>{delivery.sellerName}</strong><br />{delivery.pickupAddress}
                          </td>
                          <td style={{ padding: 10, borderBottom: '1px solid #e5e7eb', verticalAlign: 'top' }}>
                            <strong>{delivery.customerName}</strong><br />{delivery.deliveryAddress}
                          </td>
                          <td style={{ padding: 10, borderBottom: '1px solid #e5e7eb', verticalAlign: 'top' }}>
                            {trackingStages(delivery).map(stage => (
                              <div key={stage.label} style={{ marginBottom: 4 }}>
                                <strong>{stage.label}:</strong> {stage.time ? formatDateTime(stage.time) : 'Pending'}
                              </div>
                            ))}
                            {delivery.deliveryPhotoUrl && (
                              <a href={`${process.env.NEXT_PUBLIC_API_BASE_URL ?? 'http://localhost:8081'}${delivery.deliveryPhotoUrl}`}
                                target="_blank" rel="noreferrer">View delivery proof</a>
                            )}
                          </td>
                          <td style={{ padding: 10, borderBottom: '1px solid #e5e7eb', verticalAlign: 'top' }}>
                            <strong>₹{Number(delivery.deliveryPayoutAmount ?? 0).toFixed(2)}</strong><br />
                            {delivery.courierPaymentConfirmed ? 'Paid to you' : 'Awaiting seller payment'}
                          </td>
                          <td style={{ padding: 10, borderBottom: '1px solid #e5e7eb', verticalAlign: 'top' }}>
                            {delivery.sellerPayoutStatus.replaceAll('_', ' ')}
                            <div className="muted">Courier fee: {delivery.courierPayoutStatus.replaceAll('_', ' ')}</div>
                          </td>
                        </tr>
                      ))}
                      {visibleDeliveries.length === 0 && (
                        <tr><td colSpan={7} style={{ padding: 16, textAlign: 'center' }}>No deliveries match this filter.</td></tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </section>
              {actionableDeliveries.length > 0 && <h2>Action required</h2>}
              <div style={{ display: 'grid', gap: 16 }}>
              {actionableDeliveries.map(delivery => (
                <section className="admin-card" key={delivery.assignmentId} style={{ padding: 20 }}>
                  <h2 style={{ marginTop: 0 }}>
                    Order #{delivery.orderId} · {delivery.deliveryConfirmed
                      ? 'Delivered to address'
                      : delivery.outForDeliveryAt
                        ? 'Out for delivery'
                        : delivery.pickupConfirmed
                          ? 'Picked up from seller'
                        : formatOrderStatus(delivery.orderStatus)}
                  </h2>
                  <p><strong>Pickup shop:</strong> {delivery.sellerName}</p>
                  {delivery.sellerContactName && <p><strong>Seller contact:</strong> {delivery.sellerContactName}</p>}
                  <p><strong>Pickup address:</strong> {delivery.pickupAddress}</p>
                  <p><strong>Seller phone:</strong> <a href={`tel:${delivery.pickupPhone}`}>{delivery.pickupPhone}</a></p>
                  {delivery.sellerEmail && <p><strong>Seller email:</strong> <a href={`mailto:${delivery.sellerEmail}`}>{delivery.sellerEmail}</a></p>}
                  <p><strong>Customer:</strong> {delivery.customerName}</p>
                  <p><strong>Delivery address:</strong> {delivery.deliveryAddress}</p>
                  <p><strong>Customer phone:</strong> <a href={`tel:${delivery.customerPhone}`}>{delivery.customerPhone}</a></p>
                  {delivery.customerEmail && <p><strong>Customer email:</strong> <a href={`mailto:${delivery.customerEmail}`}>{delivery.customerEmail}</a></p>}
                  <p><strong>Items:</strong> {delivery.products.join(', ')}</p>
                  <p><strong>Delivery fee paid directly by seller:</strong> ₹{Number(delivery.deliveryPayoutAmount ?? 0).toFixed(2)}</p>
                  <p><strong>Admin payout to seller:</strong> {delivery.sellerPayoutStatus.replaceAll('_', ' ')}</p>
                  {delivery.deliveryConfirmed ? (
                    <div>
                      <p><strong>Delivered to customer:</strong> {delivery.deliveredAt ? formatDateTime(delivery.deliveredAt) : 'Confirmed'}</p>
                      {delivery.deliveryPhotoUrl && (
                        <a href={`${process.env.NEXT_PUBLIC_API_BASE_URL ?? 'http://localhost:8081'}${delivery.deliveryPhotoUrl}`}
                          target="_blank" rel="noreferrer">View delivery photo</a>
                      )}
                    </div>
                  ) : delivery.canDeliver ? (
                    <div>
                      <p><strong>Delivery status:</strong> Out for delivery{delivery.outForDeliveryAt ? ` since ${formatDateTime(delivery.outForDeliveryAt)}` : ''}</p>
                      <p>The customer received the OTP by email. Ask them for it only after the product is with them. Attach a photo showing the opened product before confirming.</p>
                      <label style={{ display: 'block', marginBottom: 8 }}>
                        Customer OTP
                        <input
                          type="text"
                          inputMode="numeric"
                          autoComplete="one-time-code"
                          pattern="[0-9]{6}"
                          maxLength={6}
                          value={deliveryOtps[delivery.assignmentId] ?? ''}
                          aria-invalid={Boolean(deliveryErrors[delivery.assignmentId])}
                          aria-describedby={deliveryErrors[delivery.assignmentId]
                            ? `delivery-error-${delivery.assignmentId}`
                            : undefined}
                          onChange={event => {
                            setDeliveryOtps(current => ({
                              ...current,
                              [delivery.assignmentId]: event.target.value.replace(/\D/g, '').slice(0, 6),
                            }));
                            setDeliveryErrors(current => ({ ...current, [delivery.assignmentId]: '' }));
                          }}
                          aria-label={`Customer delivery OTP for order ${delivery.orderId}`}
                        />
                      </label>
                      <label style={{ display: 'block', marginBottom: 12 }}>
                        Photo of opened product
                        <input
                          type="file"
                          accept="image/jpeg,image/png,image/webp"
                          capture="environment"
                          onChange={event => {
                            setDeliveryPhotos(current => ({
                              ...current,
                              [delivery.assignmentId]: event.target.files?.[0] ?? null,
                            }));
                            setDeliveryErrors(current => ({ ...current, [delivery.assignmentId]: '' }));
                          }}
                          aria-label={`Photo of opened product for order ${delivery.orderId}`}
                        />
                      </label>
                      {deliveryErrors[delivery.assignmentId] && (
                        <p id={`delivery-error-${delivery.assignmentId}`} className="auth-error" role="alert" style={{ marginBottom: 12 }}>
                          {deliveryErrors[delivery.assignmentId]}
                        </p>
                      )}
                      <button
                        className="primary-button"
                        onClick={() => void confirmDelivery(delivery.assignmentId)}
                        disabled={deliverySaving === delivery.assignmentId
                          || !/^\d{6}$/.test(deliveryOtps[delivery.assignmentId] ?? '')
                          || !deliveryPhotos[delivery.assignmentId]}
                      >
                        {deliverySaving === delivery.assignmentId ? 'Confirming delivery...' : 'Confirm delivered to customer'}
                      </button>
                    </div>
                  ) : delivery.canMarkOutForDelivery ? (
                    <div>
                      <p><strong>Picked up from seller:</strong> {delivery.pickedUpAt ? formatDateTime(delivery.pickedUpAt) : 'Confirmed'}</p>
                      <button
                        className="primary-button"
                        onClick={() => void markOutForDelivery(delivery.assignmentId)}
                        disabled={outForDeliverySaving === delivery.assignmentId}
                      >
                        {outForDeliverySaving === delivery.assignmentId ? 'Updating status...' : 'Mark out for delivery'}
                      </button>
                    </div>
                  ) : delivery.pickupConfirmed ? (
                    <p><strong>Pickup confirmed:</strong> {delivery.outForDeliveryAt ? 'Out for delivery' : 'Picked up from seller'}</p>
                  ) : delivery.canConfirmCourierPayment ? (
                    <div>
                      <p role="status">
                        Ask the seller to pay you ₹{Number(delivery.deliveryPayoutAmount ?? 0).toFixed(2)} directly.
                        Confirm receipt here first; pickup status will remain unchanged until you confirm pickup separately.
                      </p>
                      <button
                        className="primary-button"
                        onClick={() => void confirmCourierPayment(delivery.assignmentId)}
                        disabled={courierPaymentSaving === delivery.assignmentId}
                      >
                        {courierPaymentSaving === delivery.assignmentId
                          ? 'Confirming payment...'
                          : `Confirm seller paid ₹${Number(delivery.deliveryPayoutAmount ?? 0).toFixed(2)}`}
                      </button>
                    </div>
                  ) : delivery.canPickup ? (
                    <div>
                      {delivery.courierPaymentConfirmed && (
                        <p role="status"><strong>Seller payment confirmed:</strong> ₹{Number(delivery.deliveryPayoutAmount ?? 0).toFixed(2)}</p>
                      )}
                      <button
                        className="primary-button"
                        onClick={() => void confirmPickup(delivery.assignmentId)}
                        disabled={pickupSaving === delivery.assignmentId}
                      >
                        {pickupSaving === delivery.assignmentId ? 'Confirming pickup...' : 'Confirm product picked up'}
                      </button>
                    </div>
                  ) : (
                    <div>
                      <p role="status">
                        <strong>Courier status update is waiting for admin payout.</strong>{' '}
                        Confirm pickup becomes available after the seller payout succeeds. Current payout status:{' '}
                        {delivery.sellerPayoutStatus.replaceAll('_', ' ')}.
                      </p>
                      <button className="primary-button" type="button" disabled>
                        Confirm pickup — waiting for admin payout
                      </button>
                      <p className="muted">
                        Ask an admin to open Admin → Settlements, find {delivery.sellerName}, and choose Pay with Cashfree.
                        Once the payout status is SUCCESS, this dashboard refreshes automatically. The seller must then pay
                        the displayed delivery fee directly to you at pickup.
                      </p>
                    </div>
                  )}
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 12, margin: '12px 0' }}>
                    {!delivery.pickupConfirmed && (
                      <a className="secondary-button" href={`https://www.google.com/maps/dir/?api=1&destination=${encodeURIComponent(delivery.pickupAddress)}`} target="_blank" rel="noreferrer">Navigate to pickup shop</a>
                    )}
                    <a
                      className="secondary-button"
                      href={`https://www.google.com/maps/dir/?api=1&destination=${encodeURIComponent(delivery.deliveryAddress)}`}
                      target="_blank"
                      rel="noreferrer"
                    >
                      <MapPin size={16} /> Navigate to delivery location
                    </a>
                  </div>
                  <small>Assigned {new Date(delivery.assignedAt).toLocaleString('en-IN')}</small>
                </section>
              ))}
              </div>
            </>
          )}
        </>
      )}
    </div>
  );
}
