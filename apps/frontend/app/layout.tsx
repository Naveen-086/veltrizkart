import './globals.css';
import type { Metadata } from 'next';
import { Providers } from './providers';

export const metadata: Metadata = {
  metadataBase: new URL(process.env.NEXT_PUBLIC_APP_URL || 'https://veltrizkart.com'),
  title: 'VeltrizKart — Better Quality at Best Price',
  description: 'Shop the best products from verified sellers. Explore electronics, fashion, home essentials and more with great offers and free delivery.',
  openGraph: {
    title: 'VeltrizKart — Better Quality at Best Price',
    description: 'Shop the best products from verified sellers. Explore electronics, fashion, home essentials and more with great offers and free delivery.',
    images: [
      {
        url: 'https://images.pexels.com/photos/10274067/pexels-photo-10274067.jpeg?auto=compress&cs=tinysrgb&h=650&w=940',
      },
    ],
  },
  twitter: {
    card: 'summary_large_image',
    images: [
      {
        url: 'https://images.pexels.com/photos/10274067/pexels-photo-10274067.jpeg?auto=compress&cs=tinysrgb&h=650&w=940',
      },
    ],
  },
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en">
      <head>
        <link rel="preconnect" href="https://fonts.googleapis.com" />
        <link rel="preconnect" href="https://fonts.gstatic.com" crossOrigin="" />
        <link href="https://fonts.googleapis.com/css2?family=Cormorant+Garamond:wght@400;500;600;700&family=DM+Sans:wght@400;500;600;700&display=swap" rel="stylesheet" />
      </head>
      <body>
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
