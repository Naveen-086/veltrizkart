import type {
  User, Product, Category, Order, Review, Address, SellerApplication, AdminSeller,
  DashboardStats, SellerDashboardStats, PaginatedResponse, ApiResponse, PendingProductImage, PaymentOrder,
} from '@/types';

const API_BASE_URL = (process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8081').replace(/\/$/, '');
const resolveApiUrl = (url: string) => url.startsWith('/') ? `${API_BASE_URL}${url}` : url;

class ApiError extends Error {
  constructor(message: string, readonly status: number) {
    super(message);
    this.name = 'ApiError';
  }
}

const getResponseErrorMessage = (errorData: any, status: number, statusText: string): string => {
  const message = errorData?.message ?? errorData?.detail ?? errorData?.title;
  if (typeof message === 'string' && message.trim()) return message;

  if (Array.isArray(errorData?.errors)) {
    const messages = errorData.errors
      .map((error: any) => typeof error === 'string' ? error : error?.defaultMessage ?? error?.message)
      .filter((value: unknown): value is string => typeof value === 'string' && Boolean(value.trim()));
    if (messages.length) return messages.join('. ');
  }

  if (errorData?.fields && typeof errorData.fields === 'object') {
    const messages = Object.values(errorData.fields)
      .filter((value): value is string => typeof value === 'string' && Boolean(value.trim()));
    if (messages.length) return messages.join('. ');
  }

  return `Request failed (${status}${statusText ? `: ${statusText}` : ''}). Please try again.`;
};

const requiresAuthentication = (pathname: string): boolean =>
  ['/account', '/admin', '/checkout', '/notifications', '/orders', '/seller', '/wishlist'].some(
    (route) => pathname === route || pathname.startsWith(`${route}/`),
  );

const getAuthHeaders = (): HeadersInit => {
  if (typeof window === 'undefined') return {};
  const token = localStorage.getItem('token');
  return token ? { Authorization: `Bearer ${token}` } : {};
};

const fetchApi = async <T>(endpoint: string, options: RequestInit = {}): Promise<T> => {
  const url = `${API_BASE_URL}${endpoint.startsWith('/') ? endpoint : `/${endpoint}`}`;

  const currentToken = typeof window !== 'undefined' ? localStorage.getItem('token') : null;
  const isFormData = typeof FormData !== 'undefined' && options.body instanceof FormData;
  const headers = {
    ...(!isFormData ? { 'Content-Type': 'application/json' } : {}),
    ...(currentToken ? { Authorization: `Bearer ${currentToken}` } : {}),
    ...options.headers,
  };

  let response: Response;
  try {
    response = await fetch(url, { ...options, cache: options.cache ?? 'no-store', headers });
  } catch (error) {
    if (error instanceof TypeError) {
      throw new Error('Unable to connect to VeltrizKart. Check your internet connection and try again.');
    }
    throw error;
  }

  if (!response.ok) {
    const isAuthenticationRequest = ['/api/auth/login', '/api/auth/register'].includes(endpoint.split('?')[0]);
    const isProtectedPage = typeof window !== 'undefined' && requiresAuthentication(window.location.pathname);

    if (response.status === 401 && !isAuthenticationRequest && typeof window !== 'undefined') {
      const tokenAfterRequest = localStorage.getItem('token');
      // Only redirect and clear if the token hasn't changed while the request was in flight
      if (currentToken && tokenAfterRequest === currentToken) {
        localStorage.removeItem('token');
      }
      if (isProtectedPage) {
        const returnTo = `${window.location.pathname}${window.location.search}`;
        const loginUrl = new URL('/login', window.location.origin);
        loginUrl.searchParams.set('redirect', returnTo);
        window.location.href = `${loginUrl.pathname}${loginUrl.search}`;
        throw new ApiError(
          currentToken ? 'Your session has expired. Please log in again.' : 'Please log in to continue.',
          response.status,
        );
      }
    }

    let errorData: any = null;
    try {
      errorData = await response.json();
    } catch {
      // Some endpoints return an empty body for errors; use the HTTP status below.
    }
    throw new ApiError(getResponseErrorMessage(errorData, response.status, response.statusText), response.status);
  }

  // if response is empty (e.g. 204 No Content), return empty object
  if (response.status === 204) {
    return {} as T;
  }

  const text = await response.text();
  if (!text) {
    return {} as T;
  }
  return JSON.parse(text);
};

const ok = <T>(data: T): ApiResponse<T> => ({ success: true, data });

const flattenCategories = (categories: Category[]): Category[] =>
  categories.flatMap(({ children, ...category }) => [
    {
      ...category,
      id: String(category.id),
      parentId: category.parentId == null ? null : String(category.parentId),
    },
    ...flattenCategories(children ?? []),
  ]);

// Maps backend OrderDetailResponse shape → frontend Order type
const normalizeOrder = (o: any): Order => ({
  id: String(o.id),
  orderNumber: `#${String(o.id).padStart(6, '0')}`,
  userId: String(o.userId ?? ''),
  userName: o.customerName || o.userName,
  status: o.status === 'PLACED' ? 'PENDING' : o.status === 'PACKING' || o.status === 'READY_FOR_PICKUP' ? 'PROCESSING' : o.status,
  paymentStatus: o.paymentStatus === 'SUCCESS' ? 'PAID' : o.paymentStatus ?? 'PENDING',
  refundStatus: o.refundStatus ?? 'NONE',
  refundAmount: o.refundAmount == null ? undefined : Number(o.refundAmount),
  refundFailureReason: o.refundFailureReason ?? undefined,
  items: (o.items ?? []).map((item: any) => ({
    id: String(item.productId),
    productName: item.productName,
    sku: '',
    unitPrice: Number(item.unitPrice),
    quantity: item.quantity,
    totalPrice: Number(item.lineTotal),
    productImage: item.productImage ? resolveApiUrl(item.productImage) : undefined,
  })),
  subtotal: Number(o.totalAmount),
  shipping: 0,
  total: Number(o.totalAmount),
  address: o.shippingAddress ? {
    id: '',
    name: o.shippingAddress,
    phone: '',
    addressLine1: o.shippingAddress,
    city: '',
    state: '',
    postalCode: '',
    country: 'IN',
    isDefault: false,
  } : undefined,
  createdAt: o.createdAt ?? new Date().toISOString(),
  updatedAt: o.updatedAt ?? new Date().toISOString(),
});

// Maps backend ProductResponse shape → frontend Product type
const normalizeProduct = (p: any): Product => ({
  id: String(p.id),
  name: p.name,
  slug: p.slug,
  description: p.description ?? '',
  sku: p.sku ?? '',
  price: Number(p.price),
  compareAtPrice: p.compareAtPrice ? Number(p.compareAtPrice) : undefined,
  categoryId: String(p.categoryId ?? ''),
  categoryName: p.categoryName ?? '',
  sellerId: p.sellerId ? String(p.sellerId) : undefined,
  sellerName: p.sellerName ?? '',
  isActive: p.active ?? p.isActive ?? true,
  isApproved: p.status === 'APPROVED' || p.isApproved === true,
  status: p.status as any,
  rejectionReason: p.rejectionReason ?? '',
  stock: p.quantity ?? p.stock ?? 0,
  rating: p.rating ?? 0,
  reviewCount: p.reviewCount ?? 0,
  images: (p.imageUrls ?? []).map((url: string, i: number) => ({
    id: String(i),
    url: resolveApiUrl(url),
    isPrimary: i === 0,
    sortOrder: i,
  })),
  createdAt: p.createdAt ?? new Date().toISOString(),
  updatedAt: p.updatedAt,
});

const normalizeReview = (review: any, productId: string): Review => ({
  id: String(review.id),
  productId,
  userName: review.reviewer ?? review.userName ?? 'Customer',
  rating: Number(review.rating),
  title: review.title ?? '',
  comment: review.body ?? review.comment ?? '',
  createdAt: review.createdAt,
  moderationStatus: review.moderationStatus,
});

async function signInAtEndpoint(
  endpoint: string,
  email: string,
  password: string,
): Promise<ApiResponse<{ user: User; accessToken: string }>> {
  const res = await fetchApi<{ message: string; token: string }>(endpoint, {
    method: 'POST',
    body: JSON.stringify({ email, password }),
  });
  return completeSignIn(res.token);
}

async function completeSignIn(token: string): Promise<ApiResponse<{ user: User; accessToken: string }>> {
  if (typeof window !== 'undefined') localStorage.setItem('token', token);
  try {
    const user = await api.auth.getSession();
    if (!user) throw new Error('Signed in, but your account details could not be loaded. Please try again.');
    return ok({ user, accessToken: token });
  } catch (error) {
    if (typeof window !== 'undefined') localStorage.removeItem('token');
    throw error;
  }
}

export const api = {
  notifications: {
    async list(): Promise<ApiResponse<{
      id: number;
      type: string;
      title: string;
      message: string;
      relatedType: string | null;
      relatedId: string | null;
      readAt: string | null;
      createdAt: string;
    }[]>> {
      return ok(await fetchApi<{
        id: number;
        type: string;
        title: string;
        message: string;
        relatedType: string | null;
        relatedId: string | null;
        readAt: string | null;
        createdAt: string;
      }[]>('/api/notifications'));
    },
    async unreadCount(): Promise<ApiResponse<number>> {
      const response = await fetchApi<{ count: number }>('/api/notifications/unread-count');
      return ok(response.count);
    },
    async markRead(id: number): Promise<ApiResponse<void>> {
      await fetchApi(`/api/notifications/${id}/read`, { method: 'PUT' });
      return ok(undefined);
    },
    async markAllRead(): Promise<ApiResponse<void>> {
      await fetchApi('/api/notifications/read-all', { method: 'PUT' });
      return ok(undefined);
    },
  },

  auth: {
    async login(email: string, password: string): Promise<ApiResponse<{ user: User; accessToken: string }>> {
      return signInAtEndpoint('/api/auth/login', email, password);
    },

    async register(data: { name: string; email: string; password: string; phone?: string; role: string }): Promise<ApiResponse<{ email: string }>> {
      const names = data.name.split(' ');
      const firstName = names[0];
      const lastName = names.slice(1).join(' ');
      
      const res = await fetchApi<{ message: string; userId: number; email: string }>('/api/auth/register', {
        method: 'POST',
        body: JSON.stringify({
          email: data.email,
          password: data.password,
          firstName,
          lastName,
          phone: data.phone,
          role: data.role.toUpperCase()
        }),
      });
      
      return ok({ email: res.email });
    },

    async activate(token: string): Promise<ApiResponse<{ message: string }>> {
      const res = await fetchApi<{ message: string }>(
        `/api/auth/activate?token=${encodeURIComponent(token)}`,
        { method: 'POST' },
      );
      return ok(res);
    },

    async getSession(): Promise<User | null> {
      try {
        const res = await fetchApi<any>('/api/auth/me');
        return res as User;
      } catch (error) {
        if (error instanceof ApiError && error.status === 401) return null;
        throw error;
      }
    },

    async signOut(): Promise<void> {
      if (typeof window !== 'undefined') {
        localStorage.removeItem('token');
      }
    },
  },

  customer: {
    async me(): Promise<ApiResponse<User>> { 
      const session = await api.auth.getSession();
      if (!session) throw new Error('Not authenticated');
      return ok(session);
    },
    async updateProfile(data: Partial<User>): Promise<ApiResponse<User>> { 
      const [firstName = '', ...lastNameParts] = (data.name || '').trim().split(/\s+/);
      const res = await fetchApi<User>('/api/customer/me', {
        method: 'PUT',
        body: JSON.stringify({ firstName, lastName: lastNameParts.join(' '), phone: data.phone }),
      });
      return ok(res);
    },
    async getAddresses(): Promise<ApiResponse<Address[]>> { 
      const res = await fetchApi<any[]>('/api/customer/addresses');
      return ok(res.map(a => ({ ...a, name: a.fullName, isDefault: a.defaultAddress })));
    },
    async addAddress(data: Omit<Address, 'id'>): Promise<ApiResponse<Address>> { 
      const payload = { ...data, fullName: data.name, defaultAddress: data.isDefault };
      const res = await fetchApi<any>('/api/customer/addresses', { method: 'POST', body: JSON.stringify(payload) });
      return ok({ ...res, name: res.fullName, isDefault: res.defaultAddress });
    },
    async setDefaultAddress(id: string): Promise<ApiResponse<Address>> { 
      const res = await fetchApi<any>(`/api/customer/addresses/${id}/default`, { method: 'PUT' });
      return ok({ ...res, name: res.fullName, isDefault: res.defaultAddress });
    },
  },

  products: {
    async list(params?: { page?: number; size?: number; category?: string; search?: string; sort?: string }): Promise<PaginatedResponse<Product>> {
      const raw = await fetchApi<any[]>('/api/products');
      let products = (raw ?? []).map(normalizeProduct);
      
      // Only fetch categories when a category filter is actually applied (avoids N+1)
      if (params?.category && params.category !== 'all') {
        const categories = flattenCategories(await fetchApi<Category[]>('/api/categories'));
        const targetCategory = categories.find(c => c.slug === params.category);
        if (targetCategory) {
          products = products.filter(p => p.categoryId === String(targetCategory.id));
        } else {
          products = []; // Category not found
        }
      }
      if (params?.search) {
        const s = params.search.toLowerCase().trim();
        products = products.filter(p =>
          p.name.toLowerCase().includes(s) ||
          p.description?.toLowerCase().includes(s) ||
          p.categoryName?.toLowerCase().includes(s)
        );
      }

      if (params?.sort) {
        products = [...products].sort((a, b) => {
          if (params.sort === 'price-asc') return a.price - b.price;
          if (params.sort === 'price-desc') return b.price - a.price;
          if (params.sort === 'rating') return (b.rating ?? 0) - (a.rating ?? 0);
          return Number(a.id) - Number(b.id);
        });
      }

      return {
        content: products,
        totalElements: products.length,
        totalPages: 1,
        page: 0,
        size: products.length
      };
    },

    async getBySlug(slug: string): Promise<ApiResponse<Product>> {
      const res = await fetchApi<any>(`/api/products/detail/${slug}`);
      return ok(normalizeProduct(res));
    },

    async getBySeller(sellerId: string): Promise<ApiResponse<Product[]>> {
      const res = await fetchApi<any[]>('/api/products/seller');
      return ok((res ?? []).map(normalizeProduct));
    },

    async create(data: Partial<Product>): Promise<ApiResponse<Product>> {
      const res = await fetchApi<any>('/api/products/seller', { method: 'POST', body: JSON.stringify(data) });
      return ok(normalizeProduct(res));
    },

    async update(id: string, data: Partial<Product>): Promise<ApiResponse<Product>> {
      const res = await fetchApi<any>(`/api/products/seller/${id}`, { method: 'PUT', body: JSON.stringify(data) });
      return ok(normalizeProduct(res));
    },

    async suspend(id: string): Promise<ApiResponse<Product>> {
      const res = await fetchApi<any>(`/api/products/seller/${id}/suspend`, { method: 'PUT' });
      return ok(normalizeProduct(res));
    },

    async activate(id: string): Promise<ApiResponse<Product>> {
      const res = await fetchApi<any>(`/api/products/seller/${id}/activate`, { method: 'PUT' });
      return ok(normalizeProduct(res));
    },

    async deleteProduct(id: string): Promise<ApiResponse<void>> {
      await fetchApi(`/api/products/seller/${id}`, { method: 'DELETE' });
      return ok(undefined);
    },

    async getPending(): Promise<ApiResponse<Product[]>> {
      const res = await fetchApi<any[]>('/api/products/admin/pending');
      return ok((res ?? []).map(normalizeProduct));
    },

    async approve(id: string): Promise<ApiResponse<Product>> {
      const res = await fetchApi<any>(`/api/products/admin/${id}/approve`, { method: 'POST' });
      return ok(normalizeProduct(res));
    },

    async reject(id: string, rejectionReason: string): Promise<ApiResponse<Product>> {
      const res = await fetchApi<Product>(`/api/products/admin/${id}/reject`, {
        method: 'POST',
        body: JSON.stringify({ rejectionReason }),
      });
      return ok(res);
    },
    async suspendByAdmin(id: string): Promise<ApiResponse<Product>> {
      const res = await fetchApi<Product>(`/api/products/admin/${id}/suspend`, { method: 'PUT' });
      return ok(res);
    },
    async activateByAdmin(id: string): Promise<ApiResponse<Product>> {
      const res = await fetchApi<Product>(`/api/products/admin/${id}/activate`, { method: 'PUT' });
      return ok(res);
    },
    async hardDeleteByAdmin(id: string): Promise<ApiResponse<void>> {
      await fetchApi(`/api/products/admin/${id}/hard`, { method: 'DELETE' });
      return ok(undefined);
    },
    async getReviews(productId: string): Promise<ApiResponse<Review[]>> {
      const res = await fetchApi<Review[]>(`/api/products/${productId}/reviews`);
      return ok(res.map((review) => normalizeReview(review, productId)));
    },
    async getMyReview(productId: string): Promise<ApiResponse<{ eligible: boolean; review: Review | null }>> {
      const res = await fetchApi<{ eligible: boolean; review: any | null }>(`/api/products/${productId}/reviews/mine`);
      return ok({ eligible: res.eligible, review: res.review ? normalizeReview(res.review, productId) : null });
    },
    async addReview(productId: string, data: { rating: number; comment: string }): Promise<ApiResponse<Review>> {
      const res = await fetchApi<any>(`/api/products/${productId}/reviews`, {
        method: 'POST',
        body: JSON.stringify({ rating: data.rating, body: data.comment }),
      });
      return ok(normalizeReview(res, productId));
    },
    async updateReview(productId: string, reviewId: string, data: { rating: number; comment: string }): Promise<ApiResponse<Review>> {
      const res = await fetchApi<any>(`/api/products/${productId}/reviews/${reviewId}`, {
        method: 'PUT',
        body: JSON.stringify({ rating: data.rating, body: data.comment }),
      });
      return ok(normalizeReview(res, productId));
    },
  },

  categories: {
    async list(): Promise<ApiResponse<Category[]>> {
      const res = await fetchApi<Category[]>('/api/categories');
      return ok(flattenCategories(res));
    },
    async listAll(): Promise<ApiResponse<Category[]>> {
      const res = await fetchApi<Category[]>('/api/categories/admin');
      return ok(flattenCategories(res));
    },
    async create(data: Partial<Category>): Promise<ApiResponse<Category>> {
      const res = await fetchApi<Category>('/api/categories/admin', { method: 'POST', body: JSON.stringify(data) });
      return ok(res);
    },
    async update(id: string, data: Partial<Category>): Promise<ApiResponse<Category>> { 
      const res = await fetchApi<Category>(`/api/categories/admin/${id}`, { method: 'PUT', body: JSON.stringify(data) });
      return ok(res);
    },
    async activate(id: string): Promise<ApiResponse<void>> {
      await fetchApi(`/api/categories/admin/${id}/activate`, { method: 'POST' });
      return ok(undefined);
    },
    async remove(id: string): Promise<ApiResponse<void>> { 
      await fetchApi(`/api/categories/admin/${id}`, { method: 'DELETE' });
      return ok(undefined);
    },
    async hardDelete(id: string): Promise<ApiResponse<void>> {
      await fetchApi(`/api/categories/admin/${id}/hard`, { method: 'DELETE' });
      return ok(undefined);
    },
  },

  cart: {
    async get(): Promise<ApiResponse<any>> {
      const res = await fetchApi<any>('/api/cart');
      return ok(res);
    },
    async addItem(data: any): Promise<ApiResponse<any>> {
      const res = await fetchApi<any>('/api/cart/items', { method: 'POST', body: JSON.stringify(data) });
      return ok(res);
    },
    async updateItem(itemId: string, quantity: number): Promise<ApiResponse<any>> {
      const res = await fetchApi<any>(`/api/cart/items/${itemId}?quantity=${encodeURIComponent(quantity)}`, { method: 'PUT' });
      return ok(res);
    },
    async removeItem(itemId: string): Promise<ApiResponse<any>> {
      await fetchApi<any>(`/api/cart/items/${itemId}`, { method: 'DELETE' });
      return ok(undefined);
    },
    async clear(): Promise<ApiResponse<any>> {
      await fetchApi<any>('/api/cart', { method: 'DELETE' });
      return ok(undefined);
    }
  },

  orders: {
    async list(): Promise<ApiResponse<Order[]>> { 
      const res = await fetchApi<any[]>('/api/orders');
      return ok((res ?? []).map(normalizeOrder));
    },
    async getById(id: string): Promise<ApiResponse<Order>> { 
      const res = await fetchApi<any>(`/api/orders/${id}`);
      return ok(normalizeOrder(res));
    },
    async create(data: Partial<Order>): Promise<ApiResponse<Order>> { 
      const res = await fetchApi<any>('/api/orders', { method: 'POST', body: JSON.stringify(data) });
      return ok(normalizeOrder(res));
    },
    async cancel(id: string): Promise<ApiResponse<Order>> { 
      const res = await fetchApi<any>(`/api/orders/${id}/cancel`, { method: 'PUT' });
      return ok(normalizeOrder(res));
    },
  },

  payments: {
    async createOrder(orderId: string): Promise<ApiResponse<PaymentOrder>> {
      try {
        const res = await fetchApi<PaymentOrder>(`/api/payments/orders/${orderId}`, {
          method: 'POST',
          signal: AbortSignal.timeout(30_000),
        });
        return ok(res);
      } catch (error) {
        if (error instanceof DOMException && error.name === 'TimeoutError') {
          throw new Error('Cashfree is taking too long to respond. Please try again.');
        }
        throw error;
      }
    },
    async retryOrder(orderId: string): Promise<ApiResponse<PaymentOrder>> {
      const res = await fetchApi<PaymentOrder>(`/api/payments/orders/${orderId}/retry`, {
        method: 'POST',
        signal: AbortSignal.timeout(30_000),
      });
      return ok(res);
    },
    async verify(orderId: string, providerOrderId: string): Promise<ApiResponse<PaymentOrder>> {
      const query = new URLSearchParams({ cashfree_order_id: providerOrderId });
      try {
        const res = await fetchApi<PaymentOrder>(`/api/payments/orders/${orderId}/verify?${query.toString()}`, {
          signal: AbortSignal.timeout(30_000),
        });
        return ok(res);
      } catch (error) {
        if (error instanceof DOMException && error.name === 'TimeoutError') {
          throw new Error('Cashfree is taking too long to confirm payment. Retry the checkout to verify it.');
        }
        throw error;
      }
    },
  },

  admin: {
    async getCommissionRate(): Promise<ApiResponse<number>> {
      const res = await fetchApi<{ commissionRate: number }>('/api/admin/settings/commission');
      return ok(res.commissionRate);
    },
    async updateCommissionRate(commissionRate: number): Promise<ApiResponse<number>> {
      const res = await fetchApi<{ commissionRate: number }>('/api/admin/settings/commission', {
        method: 'PUT',
        body: JSON.stringify({ commissionRate }),
      });
      return ok(res.commissionRate);
    },
    async getLowStockThreshold(): Promise<ApiResponse<number>> {
      const res = await fetchApi<{ lowStockThreshold: number }>('/api/admin/settings/inventory');
      return ok(res.lowStockThreshold);
    },
    async updateLowStockThreshold(lowStockThreshold: number): Promise<ApiResponse<number>> {
      const res = await fetchApi<{ lowStockThreshold: number }>('/api/admin/settings/inventory', {
        method: 'PUT',
        body: JSON.stringify({ lowStockThreshold }),
      });
      return ok(res.lowStockThreshold);
    },
    async getPendingReviews(): Promise<ApiResponse<Array<{
      id: number;
      productId: number;
      productName: string;
      review: Review;
    }>>> {
      const res = await fetchApi<Array<{
        id: number;
        productId: number;
        productName: string;
        review: any;
      }>>('/api/admin/product-reviews/pending');
      return ok(res.map(item => ({
        ...item,
        review: normalizeReview(item.review, String(item.productId)),
      })));
    },
    async moderateReview(id: string, action: 'approve' | 'reject'): Promise<ApiResponse<void>> {
      await fetchApi(`/api/admin/product-reviews/${id}/${action}`, { method: 'PATCH' });
      return ok(undefined);
    },
    async getCourierApplications(): Promise<ApiResponse<Array<{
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
    }>>> {
      const res = await fetchApi<any[]>('/api/admin/courier-applications/pending');
      return ok(res);
    },
    async getApprovedCourierPartners(): Promise<ApiResponse<Array<{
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
      active: boolean;
      available: boolean;
      createdAt: string;
    }>>> {
      const res = await fetchApi<any[]>('/api/admin/courier-applications/partners');
      return ok(res);
    },
    async setCourierPartnerActive(id: number, active: boolean): Promise<ApiResponse<{
      id: number;
      active: boolean;
      available: boolean;
    }>> {
      const res = await fetchApi<{ id: number; active: boolean; available: boolean }>(
        `/api/admin/courier-applications/partners/${id}/status`,
        { method: 'PATCH', body: JSON.stringify({ active }) },
      );
      return ok(res);
    },
    async reviewCourierApplication(id: number, action: 'approve' | 'reject'): Promise<ApiResponse<void>> {
      await fetchApi(`/api/admin/courier-applications/${id}/${action}`, { method: 'POST' });
      return ok(undefined);
    },
    async dashboard(): Promise<ApiResponse<DashboardStats>> { 
      const res = await fetchApi<DashboardStats>('/api/admin/dashboard');
      return ok(res);
    },
    async getProducts(): Promise<ApiResponse<Product[]>> {
      const res = await fetchApi<any[]>('/api/products/admin');
      return ok((res ?? []).map(normalizeProduct));
    },
    async addProductImage(productId: string, imageUrl: string): Promise<ApiResponse<any>> {
      const res = await fetchApi<any>(`/api/product-images/admin/${productId}`, { method: 'POST', body: JSON.stringify({ originalUrl: imageUrl, marketplaceUrl: imageUrl }) });
      return ok(res);
    },
    async getProductImages(productId: string): Promise<ApiResponse<any[]>> {
      const res = await fetchApi<any[]>(`/api/product-images/admin/product/${productId}`);
      return ok(res);
    },
    async getOrders(): Promise<ApiResponse<Order[]>> { 
      const res = await fetchApi<any[]>('/api/admin/order-details');
      return ok((res ?? []).map(normalizeOrder));
    },
    async refundOrder(orderId: string): Promise<ApiResponse<{
      orderId: number;
      paymentStatus: string;
      refundStatus: string;
      refundAmount: number;
      refundFailureReason?: string;
      providerRefundId?: string;
    }>> {
      const res = await fetchApi<any>(`/api/admin/orders/${orderId}/refund`, { method: 'POST' });
      return ok(res);
    },
    async getCustomers(): Promise<ApiResponse<User[]>> {
      const res = await fetchApi<User[]>('/api/admin/users/customers');
      return ok(res);
    },
    async getAdmins(): Promise<ApiResponse<User[]>> {
      const res = await fetchApi<User[]>('/api/admin/users/admins');
      return ok(res);
    },
    async createAdmin(data: any): Promise<ApiResponse<User>> {
      const res = await fetchApi<User>('/api/admin/users', { method: 'POST', body: JSON.stringify({ ...data, role: 'ADMIN' }) });
      return ok(res);
    },
    async updateAdminPassword(id: string, password: string): Promise<ApiResponse<void>> {
      await fetchApi(`/api/admin/users/${id}/password`, { method: 'PUT', body: JSON.stringify({ password }) });
      return ok(undefined);
    },
    async deleteAdmin(id: string): Promise<ApiResponse<void>> {
      await fetchApi(`/api/admin/users/${id}`, { method: 'DELETE' });
      return ok(undefined);
    },
    async getSellerApplications(): Promise<ApiResponse<SellerApplication[]>> { 
      const res = await fetchApi<SellerApplication[]>('/api/admin/seller-applications');
      return ok(res);
    },
    async approveSellerApplication(id: string): Promise<ApiResponse<SellerApplication>> { 
      const res = await fetchApi<SellerApplication>(`/api/admin/seller-applications/${id}/approve`, { method: 'POST' });
      return ok(res);
    },
    async rejectSellerApplication(id: string, reason = 'Rejected by admin'): Promise<ApiResponse<SellerApplication>> { 
      const res = await fetchApi<SellerApplication>(`/api/admin/seller-applications/${id}/reject`, { method: 'POST', body: JSON.stringify({ rejectionReason: reason }) });
      return ok(res);
    },
    async onboardSeller(data: {
      firstName: string; lastName: string; email: string; password: string;
      application: {
        shopName: string; contactPerson: string; phone: string; businessEmail: string;
        addressLine1: string; addressLine2?: string | null; city: string; state: string;
        postalCode: string; country: string; description?: string | null;
      };
    }): Promise<ApiResponse<any>> {
      const res = await fetchApi<any>('/api/admin/seller-applications/onboard', { method: 'POST', body: JSON.stringify(data) });
      return ok(res);
    },
    async getSellers(): Promise<ApiResponse<AdminSeller[]>> {
      const res = await fetchApi<AdminSeller[]>('/api/admin/sellers');
      return ok(res);
    },
    async getSeller(id: string): Promise<ApiResponse<AdminSeller>> {
      const res = await fetchApi<AdminSeller>(`/api/admin/sellers/${id}`);
      return ok(res);
    },
    async updateSeller(id: string, data: {
      shopName: string; contactPerson: string; phone: string; businessEmail: string;
      addressLine1: string; addressLine2?: string | null; city: string; state: string;
      postalCode: string; country: string; description?: string | null;
      payoutMethod?: 'UPI' | 'BANK'; payoutVpa?: string;
      bankAccountNumber?: string; bankIfsc?: string;
    }): Promise<ApiResponse<AdminSeller>> {
      const res = await fetchApi<AdminSeller>(`/api/admin/sellers/${id}`, {
        method: 'PUT',
        body: JSON.stringify(data),
      });
      return ok(res);
    },
    async updateSellerStatus(userId: string, status: 'ACTIVE' | 'BLOCKED' | 'SUSPENDED'): Promise<ApiResponse<void>> { 
      await fetchApi<void>(`/api/admin/sellers/${userId}/status`, { method: 'PATCH', body: JSON.stringify({ status }) });
      return ok(undefined);
    },
    async getSettlements(): Promise<ApiResponse<any[]>> {
      const res = await fetchApi<any[]>('/api/admin/settlements');
      return ok(res);
    },
    async getSellerEarnings(): Promise<ApiResponse<any[]>> {
      const res = await fetchApi<any[]>('/api/admin/settlements/earnings');
      return ok(res);
    },
    async createSettlement(sellerId: string, note: string): Promise<ApiResponse<any[]>> {
      const res = await fetchApi<any[]>('/api/admin/settlements', { method: 'POST', body: JSON.stringify({ sellerId: Number(sellerId), note }) });
      return ok(res);
    },
    async refreshSettlement(id: string): Promise<ApiResponse<any>> {
      const res = await fetchApi<any>(`/api/admin/settlements/${id}/refresh`, { method: 'POST' });
      return ok(res);
    },
    async getPendingImages(): Promise<ApiResponse<PendingProductImage[]>> {
      const res = await fetchApi<PendingProductImage[]>('/api/product-images/admin/pending');
      return ok(res.map(image => ({
        ...image,
        originalUrl: resolveApiUrl(image.originalUrl),
        marketplaceUrl: image.marketplaceUrl ? resolveApiUrl(image.marketplaceUrl) : image.marketplaceUrl,
      })));
    },
    async approveImage(id: string, marketplaceUrl: string): Promise<ApiResponse<PendingProductImage>> {
      const res = await fetchApi<any>(`/api/product-images/admin/${id}/verify`, { method: 'POST', body: JSON.stringify({ marketplaceUrl }) });
      return ok(res);
    },
    async rejectImage(id: string, rejectionReason: string): Promise<ApiResponse<PendingProductImage>> {
      const res = await fetchApi<any>(`/api/product-images/admin/${id}/reject`, { method: 'POST', body: JSON.stringify({ rejectionReason }) });
      return ok(res);
    },
  },

  courier: {
    async profile(): Promise<ApiResponse<{
      id: number;
      firstName: string;
      lastName: string | null;
      email: string;
      businessName: string;
      contactName: string;
      phone: string;
      serviceAddress: string;
      serviceCity: string;
      serviceState: string;
    }>> {
      const res = await fetchApi<{
        id: number;
        firstName: string;
        lastName: string | null;
        email: string;
        businessName: string;
        contactName: string;
        phone: string;
        serviceAddress: string;
        serviceCity: string;
        serviceState: string;
      }>('/api/courier/profile');
      return ok(res);
    },
    async updateProfile(data: {
      firstName: string;
      lastName: string;
      businessName: string;
      contactName: string;
      phone: string;
      serviceAddress: string;
      serviceCity: string;
      serviceState: string;
    }): Promise<ApiResponse<{
      id: number;
      firstName: string;
      lastName: string | null;
      email: string;
      businessName: string;
      contactName: string;
      phone: string;
      serviceAddress: string;
      serviceCity: string;
      serviceState: string;
    }>> {
      const res = await fetchApi<{
        id: number;
        firstName: string;
        lastName: string | null;
        email: string;
        businessName: string;
        contactName: string;
        phone: string;
        serviceAddress: string;
        serviceCity: string;
        serviceState: string;
      }>('/api/courier/profile', { method: 'PUT', body: JSON.stringify(data) });
      return ok(res);
    },
    async login(email: string, password: string): Promise<ApiResponse<{ user: User; accessToken: string }>> {
      return signInAtEndpoint('/api/courier/auth/login', email, password);
    },
    async register(data: {
      firstName: string;
      lastName: string;
      email: string;
      password: string;
      businessName?: string;
      phone: string;
      serviceAddress: string;
      serviceCity: string;
      serviceState: string;
      latitude?: number;
      longitude?: number;
    }): Promise<ApiResponse<{
      id: number;
      status: string;
      activationEmailSent: boolean;
    }>> {
      const res = await fetchApi<{ id: number; status: string; activationEmailSent: boolean }>('/api/courier/applications', {
        method: 'POST',
        body: JSON.stringify(data),
      });
      return ok(res);
    },
    async resendActivation(email: string): Promise<ApiResponse<{ message: string }>> {
      const res = await fetchApi<{ message: string }>('/api/courier/auth/activation/resend', {
        method: 'POST',
        body: JSON.stringify({ email }),
      });
      return ok(res);
    },
    async application(): Promise<ApiResponse<{
      id: number;
      applicantName: string;
      businessName: string;
      serviceAddress: string;
      serviceCity: string;
      serviceState: string;
      status: string;
      createdAt: string;
    }>> {
      const res = await fetchApi<{
        id: number;
        applicantName: string;
        businessName: string;
        serviceAddress: string;
        serviceCity: string;
        serviceState: string;
        status: string;
        createdAt: string;
      }>('/api/courier/application');
      return ok(res);
    },
    async getAvailability(): Promise<ApiResponse<{ available: boolean }>> {
      const res = await fetchApi<{ available: boolean }>('/api/courier/availability');
      return ok(res);
    },
    async confirmCourierPayment(assignmentId: number): Promise<ApiResponse<{ message: string }>> {
      const res = await fetchApi<{ message: string }>(
        `/api/courier/deliveries/${assignmentId}/courier-payment`,
        { method: 'POST' },
      );
      return ok(res);
    },
    async confirmPickup(assignmentId: number): Promise<ApiResponse<{ message: string }>> {
      const res = await fetchApi<{ message: string }>(`/api/courier/deliveries/${assignmentId}/pickup`, {
        method: 'POST',
      });
      return ok(res);
    },
    async confirmDelivery(assignmentId: number, otp: string, photo: File): Promise<ApiResponse<{ message: string }>> {
      const body = new FormData();
      body.append('otp', otp);
      body.append('photo', photo);
      const res = await fetchApi<{ message: string }>(`/api/courier/deliveries/${assignmentId}/delivered`, {
        method: 'POST',
        body,
      });
      return ok(res);
    },
    async markOutForDelivery(assignmentId: number): Promise<ApiResponse<{ message: string }>> {
      const res = await fetchApi<{ message: string }>(`/api/courier/deliveries/${assignmentId}/out-for-delivery`, {
        method: 'POST',
      });
      return ok(res);
    },
    async getDeliveries(): Promise<ApiResponse<Array<{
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
    }>>> {
      const res = await fetchApi<any[]>('/api/courier/deliveries');
      return ok(res);
    },
    async setAvailability(available: boolean): Promise<ApiResponse<{ available: boolean }>> {
      const res = await fetchApi<{ available: boolean }>('/api/courier/availability', {
        method: 'PATCH',
        body: JSON.stringify({ available }),
      });
      return ok(res);
    },
  },

  seller: {
    async dashboard(): Promise<ApiResponse<SellerDashboardStats>> { 
      const res = await fetchApi<any>('/api/seller/earnings');
      return ok({
        totalRevenue: Number(res?.grossRevenue || 0),
        totalOrders: Number(res?.totalOrders || 0),
        totalProducts: 0,
        payoutHistory: [],
        recentOrders: [],
        earnings: {
            gross: Number(res?.grossRevenue || 0),
            commission: Number(res?.commissionAmount || 0),
            net: Number(res?.netRevenue || 0),
            settled: Number(res?.settledAmount || 0),
            pending: Number(res?.pendingAmount || 0)
        }
      } as any);
    },
    async profile(): Promise<ApiResponse<{
      id: string; userId: string; businessName: string; businessEmail: string;
      gstNumber: string; isApproved: boolean; payoutMethod?: string; payoutDestinationMasked?: string;
    }>> {
      const res = await fetchApi<any>('/api/seller/profile');
      return ok(res);
    },
    async updateProfile(data: {
      shopName: string; contactPerson: string; phone: string; businessEmail: string;
      addressLine1: string; addressLine2?: string; city: string; state: string;
      postalCode: string; country: string; description?: string;
      payoutMethod?: 'UPI' | 'BANK'; payoutVpa?: string;
      bankAccountNumber?: string; bankIfsc?: string;
    }): Promise<ApiResponse<any>> {
      const res = await fetchApi<any>('/api/seller/profile', { method: 'PUT', body: JSON.stringify(data) });
      return ok(res);
    },
    async submitApplication(data: {
      shopName: string; contactPerson: string; phone: string; businessEmail: string;
      addressLine1: string; addressLine2?: string; city: string; state: string;
      postalCode: string; country: string; description?: string;
    }): Promise<ApiResponse<SellerApplication>> {
      const res = await fetchApi<SellerApplication>('/api/customer/seller-applications', { method: 'POST', body: JSON.stringify(data) });
      return ok(res);
    },
    async updateOrderStatus(id: string, status: string): Promise<ApiResponse<Order>> { 
      const res = await fetchApi<any>(`/api/orders/seller/${id}/status?status=${status}`, { method: 'PUT' });
      return ok(normalizeOrder(res));
    },
    async addProductImage(productId: string, originalUrl: string): Promise<ApiResponse<any>> {
      const res = await fetchApi<any>(`/api/product-images/seller/${productId}`, { method: 'POST', body: JSON.stringify({ originalUrl }) });
      return ok(res);
    },
    async uploadProductImage(productId: string, file: File): Promise<ApiResponse<any>> {
      const formData = new FormData();
      formData.append('file', file);
      const res = await fetchApi<any>(`/api/product-images/seller/${productId}/upload`, {
        method: 'POST',
        body: formData,
      });
      return ok(res);
    },
    async getOrders(): Promise<ApiResponse<any[]>> {
      const res = await fetchApi<any[]>('/api/orders/seller');
      return ok(res ?? []);
    },
    async setCourierPayout(orderId: string, amount: number): Promise<ApiResponse<any>> {
      const res = await fetchApi<any>(`/api/orders/seller/${orderId}/courier-payout`, {
        method: 'PUT',
        body: JSON.stringify({ amount }),
      });
      return ok(res);
    },
    async retryCourierAssignment(orderId: string): Promise<ApiResponse<void>> {
      await fetchApi<void>(`/api/orders/seller/${orderId}/courier/assignment/retry`, {
        method: 'POST',
      });
      return ok(undefined);
    },
    async getNotifications(): Promise<ApiResponse<any[]>> {
      const res = await fetchApi<any[]>('/api/seller/notifications');
      return ok(res ?? []);
    },
    async markNotificationRead(id: number): Promise<ApiResponse<any>> {
      const res = await fetchApi<any>(`/api/seller/notifications/${id}/read`, { method: 'PUT' });
      return ok(res);
    },
    async getSettlements(): Promise<ApiResponse<any[]>> {
      const res = await fetchApi<any[]>('/api/seller/settlements');
      return ok(res);
    },
  },
};
