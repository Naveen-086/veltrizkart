'use client';

import { useEffect } from 'react';
import Image from 'next/image';

interface WelcomeAnimationProps {
  name: string;
  onComplete: () => void;
}

export function WelcomeAnimation({ name, onComplete }: WelcomeAnimationProps) {
  useEffect(() => {
    const timeout = window.setTimeout(onComplete, 2500);
    return () => window.clearTimeout(timeout);
  }, [onComplete]);

  return (
    <main className="welcome-animation" role="status" aria-live="polite">
      <div className="welcome-animation-glow" aria-hidden="true" />
      <div className="welcome-animation-content">
        <div className="welcome-animation-logo">
          <span className="welcome-animation-ring" aria-hidden="true" />
          <Image
            src="/veltrizkart-logo-main-removebg-preview.png"
            alt="VeltrizKart"
            width={112}
            height={112}
            priority
          />
        </div>
        <p className="welcome-animation-eyebrow">VeltrizKart</p>
        <h1>Welcome, {name}!</h1>
        <p className="welcome-animation-copy">We&apos;re getting your page ready.</p>
        <div className="welcome-animation-progress" aria-hidden="true">
          <span />
        </div>
      </div>
    </main>
  );
}
