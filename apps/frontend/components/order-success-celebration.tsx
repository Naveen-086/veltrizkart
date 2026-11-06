'use client';

import { useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { Check, PartyPopper } from 'lucide-react';

const confettiPieces = Array.from({ length: 28 }, (_, index) => index);

export function OrderSuccessCelebration({ orderNumber }: { orderNumber?: string }) {
  const router = useRouter();

  useEffect(() => {
    const timeout = window.setTimeout(() => router.replace('/orders'), 4000);
    return () => window.clearTimeout(timeout);
  }, [router]);

  return (
    <main className="order-success-page">
      <div className="order-confetti" aria-hidden="true">
        {confettiPieces.map((piece) => (
          <span
            key={piece}
            style={{
              left: `${(piece * 37) % 100}%`,
              animationDelay: `${(piece % 9) * 0.14}s`,
              animationDuration: `${2.6 + (piece % 5) * 0.35}s`,
              backgroundColor: ['var(--fk-blue)', '#e6aa72', '#f2d36b', '#d87966', '#85b49a'][piece % 5],
            }}
          />
        ))}
      </div>
      <section className="order-success-card" role="status" aria-live="polite">
        <div className="order-success-burst"><PartyPopper size={23} /></div>
        <div className="order-success-check"><Check size={35} strokeWidth={3} /></div>
        <p className="order-success-eyebrow">Payment confirmed</p>
        <h1>Your order is placed!</h1>
        {orderNumber && <p className="order-success-number">Order {orderNumber}</p>}
        <p className="order-success-copy">Thanks for shopping with VeltrizKart. Your order is now on its way to your orders page.</p>
        <div className="order-success-progress" aria-hidden="true"><span /></div>
        <button className="primary-button" onClick={() => router.replace('/orders')}>
          View my orders
        </button>
      </section>
    </main>
  );
}
