'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { usePathname, useRouter } from 'next/navigation';
import { ArrowLeft, Bell, LayoutDashboard, LogOut, Truck, UserRound, Menu, X } from 'lucide-react';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { logout } from '@/store/appSlice';
import { api } from '@/lib/api';

const publicPaths = ['/courier/apply', '/courier/login'];

export default function CourierLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const dispatch = useAppDispatch();
  const user = useAppSelector(state => state.app.auth.user);
  const isAuthenticated = useAppSelector(state => state.app.auth.isAuthenticated);
  const isSessionRestored = useAppSelector(state => state.app.auth.isSessionRestored);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const isPublicPage = publicPaths.includes(pathname);
  const isApplicationStatus = pathname === '/courier/application-status';
  const hasPartnerAccess = user?.role === 'COURIER_PARTNER';
  const hasApplicationAccess = user?.role === 'COURIER_APPLICANT' || hasPartnerAccess;
  const hasAccess = isApplicationStatus ? hasApplicationAccess : hasPartnerAccess;

  useEffect(() => {
    setMobileMenuOpen(false);
  }, [pathname]);

  useEffect(() => {
    if (isPublicPage || !isSessionRestored) return;
    if (!isAuthenticated || !hasAccess) {
      router.replace('/courier/login');
    }
  }, [hasAccess, isAuthenticated, isPublicPage, isSessionRestored, router]);

  const signOut = async () => {
    await api.auth.signOut();
    dispatch(logout());
    router.replace('/courier/login');
  };

  if (isPublicPage) return children;
  if (!isSessionRestored || !isAuthenticated || !hasAccess) {
    return <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '100vh' }}>Loading courier portal...</div>;
  }

  return (
    <div className="admin-shell">
      <aside className={`admin-sidebar ${mobileMenuOpen ? 'mobile-nav-open' : ''}`}>
        <Link className="brand admin-brand" href="/"><img className="brand-logo admin-logo" src="/veltrizkart-logo-main-removebg-preview.png" alt="VeltrizKart" /></Link>
        <span className="admin-label">Courier Partner</span>
        <button
          className="mobile-nav-toggle"
          type="button"
          aria-expanded={mobileMenuOpen}
          aria-controls="courier-workspace-navigation"
          onClick={() => setMobileMenuOpen(open => !open)}
        >
          {mobileMenuOpen ? <X size={18} /> : <Menu size={18} />}
          {mobileMenuOpen ? 'Close menu' : 'Menu'}
        </button>
        <nav id="courier-workspace-navigation" onClick={() => setMobileMenuOpen(false)}>
          {hasPartnerAccess ? (
            <>
              <Link href="/courier/dashboard" className={`admin-nav-item ${pathname === '/courier/dashboard' ? 'active' : ''}`}><LayoutDashboard size={18} /> Dashboard</Link>
              <Link href="/courier/profile" className={`admin-nav-item ${pathname === '/courier/profile' ? 'active' : ''}`}><UserRound size={18} /> Profile</Link>
              <Link href="/notifications" className={`admin-nav-item ${pathname === '/notifications' ? 'active' : ''}`}><Bell size={18} /> Notifications</Link>
            </>
          ) : (
            <Link href="/courier/application-status" className="admin-nav-item active"><Truck size={18} /> Application status</Link>
          )}
        </nav>
        <button className="admin-nav-item back" style={{ background: 'none', border: 0, cursor: 'pointer', color: 'inherit', font: 'inherit' }} onClick={() => void signOut()}><LogOut size={18} /> Sign out</button>
        <Link href="/" className="admin-nav-item back"><ArrowLeft size={18} /> Back to store</Link>
      </aside>
      <div className="admin-main">{children}</div>
    </div>
  );
}
