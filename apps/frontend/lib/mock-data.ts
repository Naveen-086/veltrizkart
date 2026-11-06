import type {
  User, Address, Category, Product, Review, Order, SellerApplication, DashboardStats, SellerDashboardStats,
} from '@/types';

const img = (url: string) => url;

export const mockCategories: Category[] = [
  { id: 'cat-1', name: 'Home & Living', slug: 'home-living', description: 'Objects that make a house a home', productCount: 24 },
  { id: 'cat-2', name: 'Accessories', slug: 'accessories', description: 'Carry beautifully', productCount: 18 },
  { id: 'cat-3', name: 'Tech', slug: 'tech', description: 'Find your focus', productCount: 12 },
  { id: 'cat-4', name: 'Lifestyle', slug: 'lifestyle', description: 'The everyday edit', productCount: 16 },
];

export const mockProducts: Product[] = [
  {
    id: 'prod-1', name: 'The Everyday Tote', slug: 'the-everyday-tote', description: 'A beautifully crafted leather tote that carries everything you need and nothing you don\'t. Made from full-grain leather that ages gracefully.', sku: 'VZ-ACC-001', price: 2499, compareAtPrice: 3299, categoryId: 'cat-2', categoryName: 'Accessories', sellerId: 'seller-1', sellerName: 'Atelier Maison', isActive: true, isApproved: true, status: 'APPROVED', stock: 15, rating: 4.5, reviewCount: 23,
    images: [{ id: 'img-1', url: img('https://images.pexels.com/photos/27174542/pexels-photo-27174542.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }, { id: 'img-2', url: img('https://images.pexels.com/photos/27046146/pexels-photo-27046146.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: false, sortOrder: 1 }],
    createdAt: '2024-08-15T10:00:00Z',
  },
  {
    id: 'prod-2', name: 'Aura Wireless Headphones', slug: 'aura-wireless-headphones', description: 'Immersive sound, considered design. These wireless headphones deliver studio-quality audio with 40-hour battery life and active noise cancellation.', sku: 'VZ-TEC-001', price: 5499, categoryId: 'cat-3', categoryName: 'Tech', sellerId: 'seller-2', sellerName: 'Sound Collective', isActive: true, isApproved: true, status: 'APPROVED', stock: 8, rating: 4.8, reviewCount: 47,
    images: [{ id: 'img-3', url: img('https://images.pexels.com/photos/3394650/pexels-photo-3394650.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }, { id: 'img-4', url: img('https://images.pexels.com/photos/3394653/pexels-photo-3394653.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: false, sortOrder: 1 }],
    createdAt: '2024-09-01T10:00:00Z',
  },
  {
    id: 'prod-3', name: 'Sculptural Form Vase', slug: 'sculptural-form-vase', description: 'A minimalist ceramic vase that brings quiet sculpture to any surface. Each piece is hand-thrown and finished with a matte glaze.', sku: 'VZ-HOM-001', price: 1899, categoryId: 'cat-1', categoryName: 'Home & Living', sellerId: 'seller-1', sellerName: 'Atelier Maison', isActive: true, isApproved: true, status: 'APPROVED', stock: 22, rating: 4.3, reviewCount: 12,
    images: [{ id: 'img-5', url: img('https://images.pexels.com/photos/5793641/pexels-photo-5793641.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }],
    createdAt: '2024-08-20T10:00:00Z',
  },
  {
    id: 'prod-4', name: 'Sunday Market Edit', slug: 'sunday-market-edit', description: 'A curated set of lifestyle accessories for the weekend wanderer. Includes a canvas pouch, sunglasses case, and key clip.', sku: 'VZ-LIF-001', price: 2999, compareAtPrice: 3999, categoryId: 'cat-4', categoryName: 'Lifestyle', sellerId: 'seller-3', sellerName: 'Weekend Co.', isActive: true, isApproved: true, status: 'APPROVED', stock: 5, rating: 4.6, reviewCount: 8,
    images: [{ id: 'img-6', url: img('https://images.pexels.com/photos/34976481/pexels-photo-34976481.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }],
    createdAt: '2024-09-05T10:00:00Z',
  },
  {
    id: 'prod-5', name: 'Minimalist Wall Clock', slug: 'minimalist-wall-clock', description: 'Time, considered. A sleek wall clock with a brushed aluminum face and silent quartz movement.', sku: 'VZ-HOM-002', price: 1599, categoryId: 'cat-1', categoryName: 'Home & Living', sellerId: 'seller-1', sellerName: 'Atelier Maison', isActive: true, isApproved: true, status: 'APPROVED', stock: 3, rating: 4.2, reviewCount: 5,
    images: [{ id: 'img-7', url: img('https://images.pexels.com/photos/10274067/pexels-photo-10274067.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }],
    createdAt: '2024-08-25T10:00:00Z',
  },
  {
    id: 'prod-6', name: 'Leather Card Holder', slug: 'leather-card-holder', description: 'Slim, functional, beautiful. A vegetable-tanned leather card holder that fits in any pocket.', sku: 'VZ-ACC-002', price: 899, categoryId: 'cat-2', categoryName: 'Accessories', sellerId: 'seller-2', sellerName: 'Sound Collective', isActive: true, isApproved: true, status: 'APPROVED', stock: 30, rating: 4.7, reviewCount: 19,
    images: [{ id: 'img-8', url: img('https://images.pexels.com/photos/19869754/pexels-photo-19869754.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }],
    createdAt: '2024-09-03T10:00:00Z',
  },
  {
    id: 'prod-7', name: 'Ceramic Plant Pot', slug: 'ceramic-plant-pot', description: 'A white spherical ceramic pot for your indoor greenery. Drainage hole and saucer included.', sku: 'VZ-HOM-003', price: 1299, categoryId: 'cat-1', categoryName: 'Home & Living', sellerId: 'seller-3', sellerName: 'Weekend Co.', isActive: true, isApproved: true, status: 'APPROVED', stock: 18, rating: 4.4, reviewCount: 7,
    images: [{ id: 'img-9', url: img('https://images.pexels.com/photos/32473239/pexels-photo-32473239.png?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }],
    createdAt: '2024-08-28T10:00:00Z',
  },
  {
    id: 'prod-8', name: 'Dried Grass Bouquet', slug: 'dried-grass-bouquet', description: 'Elegant dried pampas grass for a low-maintenance, high-impact display. Arrives as a bundle of 10 stems.', sku: 'VZ-HOM-004', price: 699, categoryId: 'cat-1', categoryName: 'Home & Living', sellerId: 'seller-1', sellerName: 'Atelier Maison', isActive: true, isApproved: true, status: 'APPROVED', stock: 40, rating: 4.1, reviewCount: 3,
    images: [{ id: 'img-10', url: img('https://images.pexels.com/photos/8128872/pexels-photo-8128872.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }],
    createdAt: '2024-09-07T10:00:00Z',
  },
  {
    id: 'prod-9', name: 'Wireless Earbuds Pro', slug: 'wireless-earbuds-pro', description: 'Compact true wireless earbuds with charging case, IPX5 water resistance, and touch controls.', sku: 'VZ-TEC-002', price: 3299, compareAtPrice: 4299, categoryId: 'cat-3', categoryName: 'Tech', sellerId: 'seller-2', sellerName: 'Sound Collective', isActive: true, isApproved: true, status: 'APPROVED', stock: 12, rating: 4.6, reviewCount: 31,
    images: [{ id: 'img-11', url: img('https://images.pexels.com/photos/3394648/pexels-photo-3394648.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }],
    createdAt: '2024-09-08T10:00:00Z',
  },
  {
    id: 'prod-10', name: 'Snake Print Handbag', slug: 'snake-print-handbag', description: 'A statement handbag with elegant snake print texture. Spacious interior with zip closure and adjustable strap.', sku: 'VZ-ACC-003', price: 3799, categoryId: 'cat-2', categoryName: 'Accessories', sellerId: 'seller-3', sellerName: 'Weekend Co.', isActive: true, isApproved: true, status: 'APPROVED', stock: 7, rating: 4.5, reviewCount: 14,
    images: [{ id: 'img-12', url: img('https://images.pexels.com/photos/27174542/pexels-photo-27174542.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }],
    createdAt: '2024-09-02T10:00:00Z',
  },
  {
    id: 'prod-11', name: 'Pending: Bamboo Desk Organizer', slug: 'pending-bamboo-desk-organizer', description: 'A sustainable bamboo desk organizer with multiple compartments. Awaiting admin approval.', sku: 'VZ-HOM-005', price: 1499, categoryId: 'cat-1', categoryName: 'Home & Living', sellerId: 'seller-1', sellerName: 'Atelier Maison', isActive: false, isApproved: false, status: 'PENDING', stock: 0, rating: 0, reviewCount: 0,
    images: [{ id: 'img-13', url: img('https://images.pexels.com/photos/32541183/pexels-photo-32541183.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }],
    createdAt: '2024-09-08T14:00:00Z',
  },
  {
    id: 'prod-12', name: 'Pending: Smart Watch Band', slug: 'pending-smart-watch-band', description: 'Premium leather replacement band for smart watches. Multiple sizes available.', sku: 'VZ-TEC-003', price: 1199, categoryId: 'cat-3', categoryName: 'Tech', sellerId: 'seller-2', sellerName: 'Sound Collective', isActive: false, isApproved: false, status: 'PENDING', stock: 25, rating: 0, reviewCount: 0,
    images: [{ id: 'img-14', url: img('https://images.pexels.com/photos/3394662/pexels-photo-3394662.jpeg?auto=compress&cs=tinysrgb&h=650&w=940'), isPrimary: true, sortOrder: 0 }],
    createdAt: '2024-09-09T08:00:00Z',
  },
];

export const mockReviews: Review[] = [
  { id: 'rev-1', productId: 'prod-1', userName: 'Ananya R.', rating: 5, title: 'Beautiful quality', comment: 'The leather is gorgeous and it fits everything. Worth every rupee.', createdAt: '2024-08-20T10:00:00Z' },
  { id: 'rev-2', productId: 'prod-1', userName: 'Karthik M.', rating: 4, title: 'Great everyday bag', comment: 'Sturdy and stylish. Wish it had an inner zip pocket.', createdAt: '2024-08-22T10:00:00Z' },
  { id: 'rev-3', productId: 'prod-2', userName: 'Priya S.', rating: 5, title: 'Best headphones I\'ve owned', comment: 'Noise cancellation is incredible. Battery lasts forever.', createdAt: '2024-09-05T10:00:00Z' },
];

export const mockOrders: Order[] = [
  {
    id: 'order-1', orderNumber: 'VZ-2024-0001', userId: 'user-1', userName: 'Demo Customer', status: 'DELIVERED', paymentStatus: 'PAID',
    items: [{ id: 'oi-1', productName: 'The Everyday Tote', sku: 'VZ-ACC-001', unitPrice: 2499, quantity: 1, totalPrice: 2499, productImage: 'https://images.pexels.com/photos/27174542/pexels-photo-27174542.jpeg?auto=compress&cs=tinysrgb&h=650&w=940' }],
    subtotal: 2499, shipping: 0, total: 2499,
    address: { id: 'addr-1', name: 'Demo Customer', phone: '9876543210', addressLine1: '12 MG Road', city: 'Bengaluru', state: 'Karnataka', postalCode: '560001', country: 'India', isDefault: true },
    createdAt: '2024-08-25T10:00:00Z', updatedAt: '2024-08-28T10:00:00Z',
  },
  {
    id: 'order-2', orderNumber: 'VZ-2024-0002', userId: 'user-1', userName: 'Demo Customer', status: 'SHIPPED', paymentStatus: 'PAID',
    items: [{ id: 'oi-2', productName: 'Aura Wireless Headphones', sku: 'VZ-TEC-001', unitPrice: 5499, quantity: 1, totalPrice: 5499, productImage: 'https://images.pexels.com/photos/3394650/pexels-photo-3394650.jpeg?auto=compress&cs=tinysrgb&h=650&w=940' }, { id: 'oi-3', productName: 'Leather Card Holder', sku: 'VZ-ACC-002', unitPrice: 899, quantity: 2, totalPrice: 1798, productImage: 'https://images.pexels.com/photos/19869754/pexels-photo-19869754.jpeg?auto=compress&cs=tinysrgb&h=650&w=940' }],
    subtotal: 7297, shipping: 99, total: 7396,
    address: { id: 'addr-1', name: 'Demo Customer', phone: '9876543210', addressLine1: '12 MG Road', city: 'Bengaluru', state: 'Karnataka', postalCode: '560001', country: 'India', isDefault: true },
    createdAt: '2024-09-05T10:00:00Z', updatedAt: '2024-09-07T10:00:00Z',
  },
  {
    id: 'order-3', orderNumber: 'VZ-2024-0003', userId: 'user-2', userName: 'Another Buyer', status: 'PENDING', paymentStatus: 'PENDING',
    items: [{ id: 'oi-4', productName: 'Sculptural Form Vase', sku: 'VZ-HOM-001', unitPrice: 1899, quantity: 1, totalPrice: 1899, productImage: 'https://images.pexels.com/photos/5793641/pexels-photo-5793641.jpeg?auto=compress&cs=tinysrgb&h=650&w=940' }],
    subtotal: 1899, shipping: 99, total: 1998,
    createdAt: '2024-09-08T10:00:00Z', updatedAt: '2024-09-08T10:00:00Z',
  },
  {
    id: 'order-4', orderNumber: 'VZ-2024-0004', userId: 'user-3', userName: 'Third Customer', status: 'CONFIRMED', paymentStatus: 'PAID',
    items: [{ id: 'oi-5', productName: 'Sunday Market Edit', sku: 'VZ-LIF-001', unitPrice: 2999, quantity: 1, totalPrice: 2999, productImage: 'https://images.pexels.com/photos/34976481/pexels-photo-34976481.jpeg?auto=compress&cs=tinysrgb&h=650&w=940' }],
    subtotal: 2999, shipping: 0, total: 2999,
    createdAt: '2024-09-07T10:00:00Z', updatedAt: '2024-09-08T10:00:00Z',
  },
];

export const mockAddresses: Address[] = [
  { id: 'addr-1', name: 'Demo Customer', phone: '9876543210', addressLine1: '12 MG Road', addressLine2: 'Apt 4B', city: 'Bengaluru', state: 'Karnataka', postalCode: '560001', country: 'India', isDefault: true },
  { id: 'addr-2', name: 'Demo Customer', phone: '9876543210', addressLine1: '45 Park Street', city: 'Kolkata', state: 'West Bengal', postalCode: '700016', country: 'India', isDefault: false },
];

export const mockUsers: User[] = [
  { id: 'user-1', name: 'Demo Customer', email: 'customer@demo.com', role: 'CUSTOMER', phone: '9876543210', createdAt: '2024-08-01T10:00:00Z' },
  { id: 'user-2', name: 'Another Buyer', email: 'buyer2@demo.com', role: 'CUSTOMER', phone: '9123456780', createdAt: '2024-08-15T10:00:00Z' },
  { id: 'user-3', name: 'Third Customer', email: 'buyer3@demo.com', role: 'CUSTOMER', phone: '9988776655', createdAt: '2024-09-01T10:00:00Z' },
  { id: 'seller-1', name: 'Atelier Maison', email: 'seller1@demo.com', role: 'SELLER', phone: '9000011122', createdAt: '2024-07-15T10:00:00Z' },
  { id: 'seller-2', name: 'Sound Collective', email: 'seller2@demo.com', role: 'SELLER', phone: '9000022233', createdAt: '2024-07-20T10:00:00Z' },
  { id: 'seller-3', name: 'Weekend Co.', email: 'seller3@demo.com', role: 'SELLER', phone: '9000033344', createdAt: '2024-08-01T10:00:00Z' },
  { id: 'admin-1', name: 'Admin User', email: 'admin@demo.com', role: 'ADMIN', phone: '9111111111', createdAt: '2024-06-01T10:00:00Z' },
];

export const mockSellerApplications: SellerApplication[] = [
  { id: 'app-1', userId: 'seller-1', businessName: 'Atelier Maison', businessEmail: 'seller1@demo.com', gstNumber: '29ABCDE1234F1Z5', status: 'APPROVED', createdAt: '2024-07-15T10:00:00Z' },
  { id: 'app-2', userId: 'seller-2', businessName: 'Sound Collective', businessEmail: 'seller2@demo.com', gstNumber: '29XYZAB5678G2H6', status: 'APPROVED', createdAt: '2024-07-20T10:00:00Z' },
  { id: 'app-3', userId: 'seller-3', businessName: 'Weekend Co.', businessEmail: 'seller3@demo.com', gstNumber: '27PQRST9012I3J7', status: 'PENDING', createdAt: '2024-09-08T10:00:00Z' },
];

export const mockDashboardStats: DashboardStats = {
  totalRevenue: 128450, totalOrders: 342, totalCustomers: 1280, totalProducts: 70, lowStockProducts: 3, pendingApprovals: 2,
  recentOrders: mockOrders.slice(0, 4),
  revenueChart: [
    { month: 'Mar', revenue: 18200 }, { month: 'Apr', revenue: 22400 }, { month: 'May', revenue: 19800 }, { month: 'Jun', revenue: 28100 }, { month: 'Jul', revenue: 31200 }, { month: 'Aug', revenue: 38750 }, { month: 'Sep', revenue: 42100 },
  ],
};

export const mockSellerDashboardStats: SellerDashboardStats = {
  totalRevenue: 48200, totalOrders: 87, totalProducts: 12,
  payoutHistory: [
    { id: 'pay-1', amount: 12400, date: '2024-09-01T10:00:00Z', status: 'PAID' },
    { id: 'pay-2', amount: 9800, date: '2024-08-15T10:00:00Z', status: 'PAID' },
    { id: 'pay-3', amount: 15600, date: '2024-09-10T10:00:00Z', status: 'PENDING' },
  ],
  recentOrders: mockOrders.filter((o) => o.id === 'order-1' || o.id === 'order-2'),
};
