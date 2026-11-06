const API_BASE_URL = (process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8081').replace(/\/$/, '');

const categories = [
  { name: 'Home & Living', slug: 'home-living', description: 'Considered pieces for comfortable homes.' },
  { name: 'Accessories', slug: 'accessories', description: 'Useful everyday pieces, chosen to last.' },
  { name: 'Tech', slug: 'tech', description: 'Thoughtful technology for work and leisure.' },
  { name: 'Lifestyle', slug: 'lifestyle', description: 'Small upgrades for everyday routines.' },
];

const products = [
  {
    name: 'Sculptural Form Vase', slug: 'demo-sculptural-form-vase', categorySlug: 'home-living',
    description: 'A hand-finished ceramic vase with a quiet sculptural profile and a soft matte glaze.',
    price: 1899, quantity: 22,
    imageUrl: 'https://images.pexels.com/photos/5793641/pexels-photo-5793641.jpeg?auto=compress&cs=tinysrgb&h=650&w=940',
  },
  {
    name: 'The Everyday Tote', slug: 'demo-everyday-tote', categorySlug: 'accessories',
    description: 'A roomy carry-all designed for commutes, market mornings, and everything between.',
    price: 2499, quantity: 15,
    imageUrl: 'https://images.pexels.com/photos/27174542/pexels-photo-27174542.jpeg?auto=compress&cs=tinysrgb&h=650&w=940',
  },
  {
    name: 'Aura Wireless Headphones', slug: 'demo-aura-wireless-headphones', categorySlug: 'tech',
    description: 'Comfortable over-ear headphones with clear sound and long-lasting battery life.',
    price: 5499, quantity: 8,
    imageUrl: 'https://images.pexels.com/photos/3394650/pexels-photo-3394650.jpeg?auto=compress&cs=tinysrgb&h=650&w=940',
  },
  {
    name: 'Sunday Market Edit', slug: 'demo-sunday-market-edit', categorySlug: 'lifestyle',
    description: 'A small set of useful accessories for unhurried weekends and local market walks.',
    price: 2999, quantity: 12,
    imageUrl: 'https://images.pexels.com/photos/34976481/pexels-photo-34976481.jpeg?auto=compress&cs=tinysrgb&h=650&w=940',
  },
];

async function request(path, { token, method = 'GET', body } = {}) {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
  });
  const text = await response.text();
  const data = text ? JSON.parse(text) : null;

  if (!response.ok) {
    throw new Error(`${method} ${path} returned ${response.status}: ${data?.message || text || response.statusText}`);
  }
  return data;
}

async function login(email, password) {
  const result = await request('/api/auth/login', { method: 'POST', body: { email, password } });
  return result.token;
}

async function ensureSeller(adminToken, sellerEmail, sellerPassword) {
  const applications = await request('/api/admin/seller-applications', { token: adminToken });
  let application = applications.find((item) => item.businessEmail?.toLowerCase() === sellerEmail.toLowerCase());

  if (!application) {
    application = await request('/api/admin/seller-applications/onboard', {
      token: adminToken,
      method: 'POST',
      body: {
        email: sellerEmail,
        password: sellerPassword,
        firstName: 'Demo',
        lastName: 'Seller',
        application: {
          shopName: 'The Local Edit',
          contactPerson: 'Demo Seller',
          phone: '0000000000',
          businessEmail: sellerEmail,
          addressLine1: 'Demo Lane 1',
          city: 'Bengaluru',
          state: 'Karnataka',
          postalCode: '560001',
          country: 'India',
          description: 'A sample shop for previewing the VeltrizKart seller experience.',
        },
      },
    });
  }

  if (application.status === 'PENDING') {
    application = await request(`/api/admin/seller-applications/${application.id}/approve`, {
      token: adminToken,
      method: 'POST',
    });
  }
  if (application.status !== 'APPROVED') {
    throw new Error(`Demo seller application is ${application.status}; resolve it in the admin panel before seeding.`);
  }

  return login(sellerEmail, sellerPassword);
}

async function seed() {
  const adminEmail = process.env.DEMO_ADMIN_EMAIL;
  const adminPassword = process.env.DEMO_ADMIN_PASSWORD;
  const sellerEmail = process.env.DEMO_SELLER_EMAIL || 'sample.seller@veltrizkart.test';
  const sellerPassword = process.env.DEMO_SELLER_PASSWORD;

  if (!adminEmail || !adminPassword || !sellerPassword) {
    throw new Error('Set DEMO_ADMIN_EMAIL, DEMO_ADMIN_PASSWORD, and DEMO_SELLER_PASSWORD before running the demo seed.');
  }

  const adminToken = await login(adminEmail, adminPassword);
  const existingCategories = await request('/api/categories/admin', { token: adminToken });
  const categoriesBySlug = new Map(existingCategories.map((category) => [category.slug, category]));

  for (const category of categories) {
    if (!categoriesBySlug.has(category.slug)) {
      const created = await request('/api/categories/admin', { token: adminToken, method: 'POST', body: category });
      categoriesBySlug.set(created.slug, created);
      console.log(`Created category: ${created.name}`);
    }
  }

  const sellerToken = await ensureSeller(adminToken, sellerEmail, sellerPassword);
  const sellerProducts = await request('/api/products/seller', { token: sellerToken });
  const seededProducts = [];

  for (const item of products) {
    const category = categoriesBySlug.get(item.categorySlug);
    let product = sellerProducts.find((candidate) => candidate.slug === item.slug);
    if (!product) {
      product = await request('/api/products/seller', {
        token: sellerToken,
        method: 'POST',
        body: {
          categoryId: category.id,
          name: item.name,
          slug: item.slug,
          description: item.description,
          price: item.price,
          quantity: item.quantity,
        },
      });
      sellerProducts.push(product);
      console.log(`Created product: ${product.name}`);
    }

    const images = await request(`/api/product-images/seller/${product.id}`, { token: sellerToken });
    let image = images.find((candidate) => candidate.originalUrl === item.imageUrl && candidate.status !== 'REJECTED');
    if (!image) {
      image = await request(`/api/product-images/seller/${product.id}`, {
        token: sellerToken,
        method: 'POST',
        body: { originalUrl: item.imageUrl },
      });
    }
    if (image.status === 'UNDER_REVIEW') {
      await request(`/api/product-images/admin/${image.id}/verify`, {
        token: adminToken,
        method: 'POST',
        body: { marketplaceUrl: item.imageUrl },
      });
    }

    if (product.status === 'SUBMITTED_FOR_REVIEW') {
      product = await request(`/api/products/admin/${product.id}/approve`, {
        token: adminToken,
        method: 'POST',
      });
    }
    seededProducts.push(product);
  }

  const publicProducts = await request('/api/products');
  const visibleSlugs = new Set(publicProducts.map((product) => product.slug));
  const missingProducts = products.filter((product) => !visibleSlugs.has(product.slug));
  if (missingProducts.length) {
    throw new Error(`Seed completed, but these products are not publicly visible: ${missingProducts.map((product) => product.slug).join(', ')}`);
  }

  const publicProductsBySlug = new Map(publicProducts.map((product) => [product.slug, product]));
  const missingImages = products.filter((product) => !publicProductsBySlug.get(product.slug)?.imageUrls?.length);
  if (missingImages.length) {
    throw new Error(`Products are public but missing verified images: ${missingImages.map((product) => product.slug).join(', ')}`);
  }

  console.log(`Demo catalog verified: ${categories.length} categories, ${seededProducts.length} products, all with visible images.`);
}

seed().catch((error) => {
  console.error(error.message);
  process.exitCode = 1;
});