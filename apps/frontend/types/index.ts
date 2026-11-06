export type UserRole = 'CUSTOMER' | 'SELLER' | 'COURIER_APPLICANT' | 'COURIER_PARTNER' | 'ADMIN' | 'SUPER_ADMIN';

export interface User {
  id: string;
  name: string;
  firstName?: string;
  lastName?: string;
  email: string;
  role: UserRole;
  phone?: string;
  avatarUrl?: string;
  createdAt: string;
}

export interface Address {
  id: string;
  name: string;
  phone: string;
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  postalCode: string;
  country: string;
  isDefault: boolean;
  latitude?: number | null;
  longitude?: number | null;
}

export interface Category {
  id: string;
  parentId?: string | null;
  name: string;
  slug: string;
  description?: string;
  icon?: string;
  active?: boolean;
  productCount?: number;
  children?: Category[];
}

export interface ProductImage {
  id: string;
  url: string;
  isPrimary: boolean;
  sortOrder: number;
}

export interface Product {
  id: string;
  name: string;
  slug: string;
  description: string;
  sku: string;
  price: number;
  compareAtPrice?: number;
  categoryId: string;
  categoryName?: string;
  sellerId?: string;
  sellerName?: string;
  isActive: boolean;
  isApproved: boolean;
  status: 'PENDING' | 'SUBMITTED_FOR_REVIEW' | 'APPROVED' | 'REJECTED';
  rejectionReason?: string;
  stock: number;
  rating: number;
  reviewCount: number;
  images: ProductImage[];
  createdAt: string;
  updatedAt?: string;
}

export interface Review {
  id: string;
  productId: string;
  userName: string;
  rating: number;
  title: string;
  comment: string;
  createdAt: string;
  moderationStatus?: 'PENDING' | 'APPROVED' | 'REJECTED';
}

export interface PendingProductImage {
  id: string;
  productId: string;
  productName: string;
  originalUrl: string;
  marketplaceUrl?: string;
  status: string;
  createdAt: string;
  sellerName: string;
  sellerContact: string;
  sellerEmail: string;
}

export interface PaymentOrder {
  id: number;
  orderId: number;
  provider: string;
  providerOrderId: string;
  paymentSessionId: string;
  status: string;
  amount: number;
  currency: string;
  cashfreeMode: 'sandbox' | 'production';
}

export interface CartItem {
  id: string;
  productId: string;
  product: Product;
  quantity: number;
  unitPrice: number;
}

export type OrderStatus = 'PENDING' | 'CONFIRMED' | 'PROCESSING' | 'SHIPPED' | 'OUT_FOR_DELIVERY' | 'DELIVERED' | 'CANCELLED';
export type PaymentStatus = 'PENDING' | 'PAID' | 'FAILED' | 'REFUNDED';

export interface OrderItem {
  id: string;
  productName: string;
  sku: string;
  unitPrice: number;
  quantity: number;
  totalPrice: number;
  productImage?: string;
}

export interface Order {
  id: string;
  orderNumber: string;
  userId: string;
  userName: string;
  status: OrderStatus;
  paymentStatus: PaymentStatus;
  refundStatus?: 'NONE' | 'REQUESTED' | 'PROCESSING' | 'SUCCESS' | 'FAILED';
  refundAmount?: number;
  refundFailureReason?: string;
  items: OrderItem[];
  subtotal: number;
  shipping: number;
  total: number;
  address?: Address;
  createdAt: string;
  updatedAt: string;
}

export interface SellerApplication {
  id: string;
  userId: string;
  businessName: string;
  businessEmail: string;
  gstNumber: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  createdAt: string;
}

export interface SellerProfile {
  id: string;
  userId: string;
  businessName: string;
  businessEmail: string;
  gstNumber: string;
  isApproved: boolean;
}

export interface AdminSeller {
  id: number;
  userId: number;
  accountFirstName: string;
  accountLastName: string | null;
  accountEmail: string;
  accountPhone: string | null;
  shopName: string;
  contactPerson: string;
  phone: string;
  businessEmail: string;
  addressLine1: string;
  addressLine2: string | null;
  city: string;
  state: string;
  postalCode: string;
  country: string;
  description: string | null;
  payoutMethod: 'UPI' | 'BANK' | null;
  payoutDestinationMasked: string | null;
  status: 'ACTIVE' | 'SUSPENDED' | 'INACTIVE';
  enabled: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface DashboardStats {
  totalRevenue: number;
  totalOrders: number;
  totalCustomers: number;
  totalProducts: number;
  lowStockProducts: number;
  pendingApprovals: number;
  recentOrders: Order[];
  revenueChart: { month: string; revenue: number }[];
}

export interface SellerDashboardStats {
  totalRevenue: number;
  totalOrders: number;
  totalProducts: number;
  payoutHistory: { id: string; amount: number; date: string; status: string }[];
  recentOrders: Order[];
}

export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
}

export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data: T;
}
