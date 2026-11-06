import type { OrderStatus, PaymentStatus } from '@/types';

export function formatPrice(amount: number): string {
  return `₹${amount.toLocaleString('en-IN')}`;
}

export function formatDate(date: string): string {
  return new Date(date).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
}

export function formatDateTime(date: string): string {
  return new Date(date).toLocaleString('en-IN', { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
}

export function formatOrderStatus(status: string): string {
  if (status === 'SHIPPED') return 'Picked up from seller';
  if (status === 'OUT_FOR_DELIVERY') return 'Out for delivery';
  if (status === 'DELIVERED') return 'Delivered to address';
  return status.replaceAll('_', ' ');
}

export const orderStatusColors: Record<OrderStatus, string> = {
  PENDING: 'bg-amber-100 text-amber-700',
  CONFIRMED: 'bg-blue-100 text-blue-700',
  PROCESSING: 'bg-purple-100 text-purple-700',
  SHIPPED: 'bg-indigo-100 text-indigo-700',
  OUT_FOR_DELIVERY: 'bg-cyan-100 text-cyan-700',
  DELIVERED: 'bg-green-100 text-green-700',
  CANCELLED: 'bg-red-100 text-red-700',
};

export const paymentStatusColors: Record<PaymentStatus, string> = {
  PENDING: 'bg-amber-100 text-amber-700',
  PAID: 'bg-green-100 text-green-700',
  FAILED: 'bg-red-100 text-red-700',
  REFUNDED: 'bg-gray-100 text-gray-700',
};

export function getStatusClass(status: OrderStatus | PaymentStatus): string {
  if (status in orderStatusColors) return orderStatusColors[status as OrderStatus];
  return paymentStatusColors[status as PaymentStatus];
}
