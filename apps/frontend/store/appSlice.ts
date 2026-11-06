import { createSlice, type PayloadAction } from '@reduxjs/toolkit';
import type { User, CartItem, Product } from '@/types';

export interface AuthState {
  user: User | null;
  accessToken: string | null;
  isAuthenticated: boolean;
  isSessionRestored: boolean;
}

export interface CartState {
  items: CartItem[];
  totalQuantity: number;
  totalAmount: number;
  isRestored: boolean;
}

export interface AppState {
  auth: AuthState;
  cart: CartState;
}

const initialState: AppState = {
  auth: { user: null, accessToken: null, isAuthenticated: false, isSessionRestored: false },
  cart: { items: [], totalQuantity: 0, totalAmount: 0, isRestored: false },
};

const appSlice = createSlice({
  name: 'app',
  initialState,
  reducers: {
    loginSuccess: (state, action: PayloadAction<{ user: User; accessToken: string }>) => {
      state.auth.user = action.payload.user;
      state.auth.accessToken = action.payload.accessToken;
      state.auth.isAuthenticated = true;
      state.auth.isSessionRestored = true;
    },
    setUser: (state, action: PayloadAction<User>) => {
      state.auth.user = action.payload;
      state.auth.isAuthenticated = true;
      state.auth.isSessionRestored = true;
    },
    sessionRestored: (state) => {
      // Called when restoreSession finishes with no user (no token or expired)
      state.auth.isSessionRestored = true;
    },
    restoreCart: (state, action: PayloadAction<CartItem[]>) => {
      state.cart.items = action.payload;
      state.cart.totalQuantity = action.payload.reduce((sum, item) => sum + item.quantity, 0);
      state.cart.totalAmount = action.payload.reduce((sum, item) => sum + item.quantity * item.unitPrice, 0);
      state.cart.isRestored = true;
    },
    logout: (state) => {
      state.auth.user = null;
      state.auth.accessToken = null;
      state.auth.isAuthenticated = false;
      state.auth.isSessionRestored = true;
      state.cart.items = [];
      state.cart.totalQuantity = 0;
      state.cart.totalAmount = 0;
    },
    addToCart: (state, action: PayloadAction<{ product: Product; quantity: number }>) => {
      const { product, quantity } = action.payload;
      const maxStock = product.stock ?? 999;
      const existing = state.cart.items.find((item) => item.productId === product.id);
      if (existing) {
        // Clamp to available stock
        existing.quantity = Math.min(maxStock, existing.quantity + quantity);
      } else {
        state.cart.items.push({
          id: `cart-${Date.now()}`,
          productId: product.id,
          product,
          quantity: Math.min(maxStock, quantity),
          unitPrice: product.price,
        });
      }
      state.cart.totalQuantity = state.cart.items.reduce((sum, item) => sum + item.quantity, 0);
      state.cart.totalAmount = state.cart.items.reduce((sum, item) => sum + item.quantity * item.unitPrice, 0);
    },
    updateCartQuantity: (state, action: PayloadAction<{ itemId: string; quantity: number }>) => {
      const item = state.cart.items.find((i) => i.id === action.payload.itemId);
      if (item) {
        if (action.payload.quantity <= 0) {
          state.cart.items = state.cart.items.filter((i) => i.id !== action.payload.itemId);
        } else {
          // Clamp to available stock
          const maxStock = item.product.stock ?? 999;
          item.quantity = Math.min(maxStock, Math.max(1, action.payload.quantity));
        }
      }
      state.cart.totalQuantity = state.cart.items.reduce((sum, i) => sum + i.quantity, 0);
      state.cart.totalAmount = state.cart.items.reduce((sum, i) => sum + i.quantity * i.unitPrice, 0);
    },
    removeFromCart: (state, action: PayloadAction<string>) => {
      state.cart.items = state.cart.items.filter((i) => i.id !== action.payload);
      state.cart.totalQuantity = state.cart.items.reduce((sum, i) => sum + i.quantity, 0);
      state.cart.totalAmount = state.cart.items.reduce((sum, i) => sum + i.quantity * i.unitPrice, 0);
    },
    clearCart: (state) => {
      state.cart.items = [];
      state.cart.totalQuantity = 0;
      state.cart.totalAmount = 0;
    },
  },
});

export const { loginSuccess, setUser, sessionRestored, restoreCart, logout, addToCart, updateCartQuantity, removeFromCart, clearCart } = appSlice.actions;
export default appSlice.reducer;
