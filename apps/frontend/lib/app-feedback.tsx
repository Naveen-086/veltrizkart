'use client';

import { usePathname } from 'next/navigation';
import { createContext, useContext, useEffect, useRef, useState } from 'react';
import { CircleAlert, CircleCheck, Info, X } from 'lucide-react';
import type { Product } from '@/types';
import { CartAddedFeedback } from '@/components/cart/cart-added-feedback';

type DialogRequest =
  | { kind: 'confirm'; title: string; message: string; resolve: (value: boolean) => void }
  | { kind: 'prompt'; title: string; message: string; defaultValue: string; placeholder: string; resolve: (value: string | null) => void };

type AppFeedback = {
  success: (message: string, description?: string) => void;
  error: (message: string, description?: string) => void;
  info: (message: string, description?: string) => void;
  confirm: (message: string, title?: string) => Promise<boolean>;
  prompt: (message: string, defaultValue?: string, title?: string, placeholder?: string) => Promise<string | null>;
  cartAdded: (product: Product) => void;
};

type FeedbackToast = {
  id: number;
  kind: 'success' | 'error' | 'info';
  message: string;
  description?: string;
};

const FeedbackContext = createContext<AppFeedback | null>(null);

export function AppFeedbackProvider({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const [dialog, setDialog] = useState<DialogRequest | null>(null);
  const [inputValue, setInputValue] = useState('');
  const [toasts, setToasts] = useState<FeedbackToast[]>([]);
  const [cartAddedProduct, setCartAddedProduct] = useState<{ product: Product; key: number } | null>(null);
  const inputRef = useRef<HTMLInputElement>(null);
  const toastId = useRef(0);
  const cartAddedId = useRef(0);
  const previousPathname = useRef(pathname);

  useEffect(() => {
    if (previousPathname.current !== pathname) {
      previousPathname.current = pathname;
      setCartAddedProduct(null);
    }
  }, [pathname]);

  const addToast = (kind: FeedbackToast['kind'], message: string, description?: string) => {
    const id = ++toastId.current;
    setToasts((current) => [...current, { id, kind, message, description }].slice(-4));
    window.setTimeout(() => setToasts((current) => current.filter((item) => item.id !== id)), 4200);
  };

  const feedback: AppFeedback = {
    success: (message, description) => addToast('success', message, description),
    error: (message, description) => addToast('error', message, description),
    info: (message, description) => addToast('info', message, description),
    confirm: (message, title = 'Please confirm') => new Promise((resolve) => {
      setDialog({ kind: 'confirm', title, message, resolve });
    }),
    prompt: (message, defaultValue = '', title = 'Add a note', placeholder = '') => new Promise((resolve) => {
      setInputValue(defaultValue);
      setDialog({ kind: 'prompt', title, message, defaultValue, placeholder, resolve });
      window.setTimeout(() => inputRef.current?.focus(), 0);
    }),
    cartAdded: (product) => setCartAddedProduct({ product, key: ++cartAddedId.current }),
  };

  const closeDialog = (accepted: boolean) => {
    if (!dialog) return;
    if (dialog.kind === 'confirm') dialog.resolve(accepted);
    else dialog.resolve(accepted ? inputValue : null);
    setDialog(null);
  };

  return (
    <FeedbackContext.Provider value={feedback}>
      {children}
      <div className="app-toast-stack" aria-live="polite" aria-relevant="additions">
        {toasts.map((item) => {
          const Icon = item.kind === 'success' ? CircleCheck : item.kind === 'error' ? CircleAlert : Info;
          return (
            <div key={item.id} className={`app-toast app-toast-${item.kind}`} role={item.kind === 'error' ? 'alert' : 'status'}>
              <Icon size={19} aria-hidden="true" />
              <div className="app-toast-copy">
                <strong>{item.message}</strong>
                {item.description && <span>{item.description}</span>}
              </div>
              <button className="app-toast-dismiss" onClick={() => setToasts((current) => current.filter((toastItem) => toastItem.id !== item.id))} aria-label="Dismiss notification">
                <X size={16} />
              </button>
            </div>
          );
        })}
      </div>
      {cartAddedProduct && (
        <CartAddedFeedback key={cartAddedProduct.key} product={cartAddedProduct.product} />
      )}
      {dialog && (
        <div className="app-dialog-backdrop" onMouseDown={(event) => {
          if (event.target === event.currentTarget) closeDialog(false);
        }}>
          <section
            aria-labelledby="app-dialog-title"
            aria-describedby="app-dialog-message"
            aria-modal="true"
            className="app-dialog"
            role={dialog.kind === 'confirm' ? 'alertdialog' : 'dialog'}
          >
            <h2 id="app-dialog-title">{dialog.title}</h2>
            <p id="app-dialog-message">{dialog.message}</p>
            {dialog.kind === 'prompt' && (
              <input
                ref={inputRef}
                className="app-dialog-input"
                value={inputValue}
                onChange={(event) => setInputValue(event.target.value)}
                onKeyDown={(event) => {
                  if (event.key === 'Enter') closeDialog(true);
                  if (event.key === 'Escape') closeDialog(false);
                }}
                placeholder={dialog.placeholder}
                aria-label={dialog.title}
              />
            )}
            <div className="app-dialog-actions">
              <button className="ghost-button" onClick={() => closeDialog(false)}>
                Cancel
              </button>
              <button className="primary-button" onClick={() => closeDialog(true)}>
                {dialog.kind === 'confirm' ? 'Confirm' : 'Continue'}
              </button>
            </div>
          </section>
        </div>
      )}
    </FeedbackContext.Provider>
  );
}

export function useAppFeedback() {
  const context = useContext(FeedbackContext);
  if (!context) throw new Error('useAppFeedback must be used inside AppFeedbackProvider');
  return context;
}
