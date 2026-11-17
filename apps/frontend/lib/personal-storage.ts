const CART_STORAGE_BASE_KEY = 'veltrizkart-cart';
const WISHLIST_STORAGE_BASE_KEY = 'veltrizkart_wishlist';

const getScopedKey = (baseKey: string, userId: string | null) =>
  `${baseKey}:${userId ? `user:${encodeURIComponent(userId)}` : 'guest'}`;

export const getCartStorageKey = (userId: string | null) =>
  getScopedKey(CART_STORAGE_BASE_KEY, userId);

export const getWishlistStorageKey = (userId: string | null) =>
  getScopedKey(WISHLIST_STORAGE_BASE_KEY, userId);

export const moveLegacyStorageToGuest = (legacyKey: string, guestKey: string) => {
  const legacyValue = localStorage.getItem(legacyKey);
  if (legacyValue === null) return;

  if (localStorage.getItem(guestKey) === null) {
    localStorage.setItem(guestKey, legacyValue);
  }
  localStorage.removeItem(legacyKey);
};