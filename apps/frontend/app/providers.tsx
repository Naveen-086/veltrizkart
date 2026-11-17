'use client';

import { Provider } from 'react-redux';
import { store } from '@/store/store';
import { useEffect } from 'react';
import { api } from '@/lib/api';
import { setUser, sessionRestored, logout, restoreCart } from '@/store/appSlice';
import { AppFeedbackProvider } from '@/lib/app-feedback';
import { getCartStorageKey, moveLegacyStorageToGuest } from '@/lib/personal-storage';
import type { CartItem } from '@/types';

const LEGACY_CART_STORAGE_KEY = 'veltrizkart-cart';

const clearSavedCart = (storageKey: string) => {
  try {
    localStorage.removeItem(storageKey);
  } catch (error) {
    console.error('Could not clear the saved cart.', error);
  }
};

const isCartItem = (value: unknown): value is CartItem => {
  if (!value || typeof value !== 'object') return false;
  const item = value as Partial<CartItem>;
  const product = item.product;

  return typeof item.id === 'string'
    && typeof item.productId === 'string'
    && typeof item.quantity === 'number'
    && Number.isInteger(item.quantity)
    && item.quantity > 0
    && typeof item.unitPrice === 'number'
    && Number.isFinite(item.unitPrice)
    && item.unitPrice >= 0
    && !!product
    && typeof product.id === 'string'
    && typeof product.name === 'string'
    && typeof product.slug === 'string'
    && typeof product.stock === 'number'
    && Array.isArray(product.images)
    && product.images.every((image) => image && typeof image.url === 'string');
};

function CartPersistence() {
  useEffect(() => {
    let activeStorageKey: string | null = null;
    let restoringCart = false;

    const resolveStorageKey = () => {
      const { auth } = store.getState().app;
      if (!auth.isSessionRestored) return null;

      try {
        if (!auth.user && localStorage.getItem('token')) return null;
      } catch (error) {
        console.error('Could not determine the cart owner.', error);
        return null;
      }

      return getCartStorageKey(auth.user?.id ?? null);
    };

    const syncCartStorage = () => {
      if (restoringCart) return;
      const storageKey = resolveStorageKey();
      if (!storageKey) {
        activeStorageKey = null;
        return;
      }

      if (storageKey !== activeStorageKey) {
        activeStorageKey = storageKey;
        let items: CartItem[] = [];
        try {
          if (storageKey === getCartStorageKey(null)) {
            moveLegacyStorageToGuest(LEGACY_CART_STORAGE_KEY, storageKey);
          }
          const savedCart = localStorage.getItem(storageKey);
          if (savedCart) {
            const parsed: unknown = JSON.parse(savedCart);
            if (Array.isArray(parsed) && parsed.every(isCartItem)) {
              items = parsed;
            } else {
              console.warn('Saved cart data is invalid and has been cleared.');
              clearSavedCart(storageKey);
            }
          }
        } catch (error) {
          console.error('Could not restore the saved cart.', error);
          clearSavedCart(storageKey);
        }

        restoringCart = true;
        store.dispatch(restoreCart(items));
        restoringCart = false;
        return;
      }

      try {
        localStorage.setItem(storageKey, JSON.stringify(store.getState().app.cart.items));
      } catch (error) {
        console.error('Could not save the cart in this browser.', error);
      }
    };

    const unsubscribe = store.subscribe(syncCartStorage);
    syncCartStorage();
    return unsubscribe;
  }, []);

  return null;
}

export function Providers({ children }: { children: React.ReactNode }) {
  useEffect(() => {
    const restoreSession = async () => {
      const token = typeof window !== 'undefined' ? localStorage.getItem('token') : null;
      if (!token) {
        store.dispatch(sessionRestored());
        return;
      }

      try {
        const user = await api.auth.getSession();
        if (user) {
          store.dispatch(setUser(user));
        } else {
          // Server successfully responded but no user -> expired token
          localStorage.removeItem('token');
          store.dispatch(logout());
        }
      } catch (e) {
        // Network/backend error — don't wipe token, but mark restore as done
        store.dispatch(sessionRestored());
      }
    };

    restoreSession();
  }, []);

  return (
    <Provider store={store}>
      <CartPersistence />
      <AppFeedbackProvider>{children}</AppFeedbackProvider>
    </Provider>
  );
}
