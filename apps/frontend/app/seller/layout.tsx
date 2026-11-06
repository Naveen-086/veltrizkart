'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { usePathname } from 'next/navigation';
import { LayoutDashboard, Package, ArrowLeft, UserRound, LogOut, ShoppingBag, Loader2, Bell, Menu, X } from 'lucide-react';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { logout } from '@/store/appSlice';
import { api } from '@/lib/api';
import { useRouter } from 'next/navigation';
import { NotificationBadge } from '@/components/notifications/notification-badge';

const navItems = [
  { href: '/seller/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { href: '/seller/products', label: 'My Products', icon: Package },
  { href: '/seller/orders',   label: 'Orders',      icon: ShoppingBag },
  { href: '/notifications', label: 'Notifications', icon: Bell },
  { href: '/seller/profile',  label: 'Profile',     icon: UserRound },
];

export default function SellerLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const dispatch = useAppDispatch();
  const router = useRouter();
  const user = useAppSelector((s) => s.app.auth.user);
  const isAuthenticated = useAppSelector((s) => s.app.auth.isAuthenticated);
  const isSessionRestored = useAppSelector((s) => s.app.auth.isSessionRestored);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  useEffect(() => {
    setMobileMenuOpen(false);
  }, [pathname]);

  useEffect(() => {
    if (!isSessionRestored) return;
    if (!isAuthenticated || (user?.role !== 'SELLER' && user?.role !== 'ADMIN')) {
      router.replace('/login');
    }
  }, [isSessionRestored, isAuthenticated, user, router]);

  const handleLogout = async () => { await api.auth.signOut(); dispatch(logout()); router.push('/'); };

  if (!isSessionRestored || !isAuthenticated || (user?.role !== 'SELLER' && user?.role !== 'ADMIN')) {
    return <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '100vh' }}><Loader2 size={28} className="animate-spin" /></div>;
  }

  return (
    <div className="admin-shell">
      <aside className={`admin-sidebar ${mobileMenuOpen ? 'mobile-nav-open' : ''}`}>
        <Link className="brand admin-brand" href="/"><img className="brand-logo admin-logo" src="/veltrizkart-logo-main-removebg-preview.png" alt="VeltrizKart" /></Link>
        <span className="admin-label">Seller Center</span>
        <button
          className="mobile-nav-toggle"
          type="button"
          aria-expanded={mobileMenuOpen}
          aria-controls="seller-workspace-navigation"
          onClick={() => setMobileMenuOpen(open => !open)}
        >
          {mobileMenuOpen ? <X size={18} /> : <Menu size={18} />}
          {mobileMenuOpen ? 'Close menu' : 'Menu'}
        </button>
        <nav id="seller-workspace-navigation" onClick={() => setMobileMenuOpen(false)}>
          {navItems.map((item) => {
            const active = pathname === item.href;
            return <Link key={item.href} href={item.href} className={`admin-nav-item ${active ? 'active' : ''}`}><item.icon size={18} /> {item.label} {item.href === '/notifications' && <NotificationBadge />}</Link>;
          })}
        </nav>
        <button className="admin-nav-item back" style={{ background: 'none', border: 0, cursor: 'pointer', color: 'inherit', font: 'inherit' }} onClick={handleLogout}><LogOut size={18} /> Sign out</button>
        <Link href="/" className="admin-nav-item back"><ArrowLeft size={18} /> Back to store</Link>
      </aside>
      <div className="admin-main">{children}</div>
    </div>
  );
}
