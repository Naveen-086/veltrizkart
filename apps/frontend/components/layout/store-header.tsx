'use client';

import Link from 'next/link';
import { useState, useRef, useEffect } from 'react';
import { Menu, ShoppingCart, User, X, LogOut, ClipboardList, Search, ChevronDown, Store, Shield, Heart, ArrowRight, LayoutDashboard, Bell, Truck } from 'lucide-react';
import { useAppSelector, useAppDispatch } from '@/store/hooks';
import { logout } from '@/store/appSlice';
import { api } from '@/lib/api';
import { useRouter } from 'next/navigation';
import { NotificationBadge } from '@/components/notifications/notification-badge';

export function StoreHeader() {
  const [mobileNav, setMobileNav] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [showUserMenu, setShowUserMenu] = useState(false);
  const cartCount = useAppSelector((s) => s.app.cart.totalQuantity);
  const isAuthenticated = useAppSelector((s) => s.app.auth.isAuthenticated);
  const user = useAppSelector((s) => s.app.auth.user);
  const canAccessAdminDashboard = user?.role === 'ADMIN' || user?.role === 'SUPER_ADMIN';
  const dispatch = useAppDispatch();
  const router = useRouter();
  const userMenuRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handleClick = (e: MouseEvent) => {
      if (userMenuRef.current && !userMenuRef.current.contains(e.target as Node)) {
        setShowUserMenu(false);
      }
    };
    document.addEventListener('mousedown', handleClick);
    return () => document.removeEventListener('mousedown', handleClick);
  }, []);

  const handleLogout = async () => {
    await api.auth.signOut();
    dispatch(logout());
    setShowUserMenu(false);
    router.push('/');
  };

  return (
    <>
      <header className="site-header">
        <button className="icon-button mobile-only" aria-label="Open menu" onClick={() => setMobileNav(true)}>
          <Menu size={22} />
        </button>

        <Link className="brand" href="/" aria-label="Veltrizkart home">
          <img className="brand-logo" src="/veltrizkart-logo-main-removebg-preview.png" alt="VeltrizKart" />
        </Link>

        <nav className="desktop-nav" aria-label="Main navigation">
          <Link href="/">Home</Link>
          <Link href="/categories">Categories</Link>
          <Link href="/products">Products</Link>
          {isAuthenticated && <Link href="/orders"><ClipboardList size={15} style={{ display: 'inline', marginRight: 6, verticalAlign: 'text-bottom' }} />Orders</Link>}
          {isAuthenticated && <Link href="/notifications"><Bell size={15} style={{ display: 'inline', marginRight: 6, verticalAlign: 'text-bottom' }} />Notifications <NotificationBadge /></Link>}
          {isAuthenticated && user?.role === 'SELLER' && <Link href="/seller/dashboard"><Store size={15} style={{ display: 'inline', marginRight: 6, verticalAlign: 'text-bottom' }} />Seller</Link>}
          {isAuthenticated && user?.role === 'COURIER_PARTNER' && <Link href="/courier/dashboard"><Truck size={15} style={{ display: 'inline', marginRight: 6, verticalAlign: 'text-bottom' }} />Courier Dashboard</Link>}
          {isAuthenticated && user?.role === 'COURIER_APPLICANT' && <Link href="/courier/application-status"><Truck size={15} style={{ display: 'inline', marginRight: 6, verticalAlign: 'text-bottom' }} />Courier Application</Link>}
          {!isAuthenticated && <Link href="/courier/login"><Truck size={15} style={{ display: 'inline', marginRight: 6, verticalAlign: 'text-bottom' }} />Courier Portal</Link>}
          {isAuthenticated && canAccessAdminDashboard && <Link href="/admin/dashboard"><LayoutDashboard size={15} style={{ display: 'inline', marginRight: 6, verticalAlign: 'text-bottom' }} />Dashboard</Link>}
        </nav>

        <div className="header-actions">
          {/* User dropdown */}
          {isAuthenticated && (
            <div ref={userMenuRef} style={{ position: 'relative' }}>
              <button
                className={`icon-button profile-account-button desktop-only ${showUserMenu ? 'open' : ''}`}
                onClick={() => setShowUserMenu(!showUserMenu)}
                aria-label="Account menu"
              >
                <User size={18} />
                <span>My Profile</span>
                <ChevronDown size={14} style={{ opacity: .7, transition: 'transform .2s', transform: showUserMenu ? 'rotate(180deg)' : 'rotate(0)' }} />
              </button>

              {showUserMenu && (
                <div style={{
                  position: 'absolute',
                  right: 0,
                  top: '100%',
                  marginTop: '8px',
                  background: '#fff',
                  borderRadius: '6px',
                  boxShadow: '0 8px 32px rgba(0,0,0,.15)',
                  minWidth: '220px',
                  zIndex: 200,
                  overflow: 'hidden',
                  animation: 'fade-down .2s ease',
                }}>
                  <div style={{ padding: '16px', borderBottom: '1px solid #f0f0f0' }}>
                    <div style={{ fontSize: '14px', fontWeight: 600, color: '#212121' }}>{user?.name || `${user?.firstName} ${user?.lastName}`}</div>
                    <div style={{ fontSize: '12px', color: '#878787', marginTop: '2px' }}>{user?.email}</div>
                  </div>
                  <Link href="/account/profile" onClick={() => setShowUserMenu(false)} style={{ display: 'flex', alignItems: 'center', gap: '10px', padding: '12px 16px', fontSize: '14px', color: '#212121', transition: 'background .15s' }}
                    onMouseEnter={(e) => e.currentTarget.style.background = '#f5f5f5'}
                    onMouseLeave={(e) => e.currentTarget.style.background = 'transparent'}
                  >
                    <User size={16} style={{ color: 'var(--fk-blue)' }} /> My Profile
                  </Link>
                  <Link href="/wishlist" onClick={() => setShowUserMenu(false)} style={{ display: 'flex', alignItems: 'center', gap: '10px', padding: '12px 16px', fontSize: '14px', color: '#212121', transition: 'background .15s' }}
                    onMouseEnter={(e) => e.currentTarget.style.background = '#f5f5f5'}
                    onMouseLeave={(e) => e.currentTarget.style.background = 'transparent'}
                  >
                    <Heart size={16} style={{ color: 'var(--fk-blue)' }} /> My Wishlist
                  </Link>
                  <Link href="/orders" onClick={() => setShowUserMenu(false)} style={{ display: 'flex', alignItems: 'center', gap: '10px', padding: '12px 16px', fontSize: '14px', color: '#212121', transition: 'background .15s' }}
                    onMouseEnter={(e) => e.currentTarget.style.background = '#f5f5f5'}
                    onMouseLeave={(e) => e.currentTarget.style.background = 'transparent'}
                  >
                    <ClipboardList size={16} style={{ color: 'var(--fk-blue)' }} /> My Orders
                  </Link>
                  <button onClick={handleLogout} style={{ display: 'flex', alignItems: 'center', gap: '10px', padding: '12px 16px', fontSize: '14px', color: '#ff6161', width: '100%', textAlign: 'left', border: 0, background: 'none', cursor: 'pointer', borderTop: '1px solid #f0f0f0', transition: 'background .15s' }}
                    onMouseEnter={(e) => e.currentTarget.style.background = '#fff5f5'}
                    onMouseLeave={(e) => e.currentTarget.style.background = 'transparent'}
                  >
                    <LogOut size={16} /> Sign Out
                  </button>
                </div>
              )}
            </div>
          )}

          {!isAuthenticated && (
            <Link href="/login" className="header-signin desktop-only">Sign In</Link>
          )}

          {/* Cart Button */}
          <Link href="/cart" className="bag-button" aria-label={`${cartCount} items in cart`}>
            <ShoppingCart size={18} />
            <span className="desktop-only">Cart</span>
            <b>{cartCount}</b>
          </Link>
          {!isAuthenticated && <Link href="/register" className="header-signup desktop-only">Sign Up <ArrowRight size={14} /></Link>}
        </div>
      </header>

      {/* Mobile Menu */}
      {mobileNav && (
        <div className="mobile-menu">
          <div className="mobile-menu-top">
            <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
              <img className="brand-logo" src="/veltrizkart-logo-main-removebg-preview.png" alt="VeltrizKart" />
            </div>
            <button className="icon-button" onClick={() => setMobileNav(false)} aria-label="Close menu" style={{ color: '#212121' }}><X size={22} /></button>
          </div>

          {/* Mobile search */}
          <form onSubmit={(e) => { e.preventDefault(); if (searchQuery.trim()) { router.push(`/products?search=${encodeURIComponent(searchQuery.trim())}`); setMobileNav(false); } }}
            style={{ display: 'flex', alignItems: 'center', background: '#f1f3f6', borderRadius: '4px', padding: '0 12px', marginBottom: '16px' }}
          >
            <Search size={18} style={{ color: '#878787' }} />
            <input value={searchQuery} onChange={(e) => setSearchQuery(e.target.value)} placeholder="Search for products" style={{ border: 0, outline: 0, background: 'transparent', padding: '12px 10px', flex: 1, fontSize: '14px' }} />
          </form>

          {isAuthenticated && (
            <div style={{ padding: '12px 0', marginBottom: '8px', borderBottom: '1px solid #f0f0f0' }}>
              <div style={{ fontSize: '15px', fontWeight: 600 }}>Hello, {user?.name || user?.firstName}</div>
              <div style={{ fontSize: '12px', color: '#878787' }}>{user?.email}</div>
            </div>
          )}

          <Link href="/" onClick={() => setMobileNav(false)}>Home</Link>
          <Link href="/categories" onClick={() => setMobileNav(false)}>Categories</Link>
          <Link href="/products" onClick={() => setMobileNav(false)}>Products</Link>
          {isAuthenticated && <Link href="/orders" onClick={() => setMobileNav(false)}>Orders</Link>}
          <Link href="/cart" onClick={() => setMobileNav(false)}>Cart ({cartCount})</Link>
          {isAuthenticated ? (
            <>
              <Link href="/account/profile" onClick={() => setMobileNav(false)}>My Profile</Link>
              <Link href="/wishlist" onClick={() => setMobileNav(false)}>My Wishlist</Link>
              <Link href="/notifications" onClick={() => setMobileNav(false)} style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <Bell size={16} /> Notifications <NotificationBadge />
              </Link>
              {user?.role === 'SELLER' && <Link href="/seller/dashboard" onClick={() => setMobileNav(false)}>Seller Dashboard</Link>}
              {user?.role === 'COURIER_PARTNER' && <Link href="/courier/dashboard" onClick={() => setMobileNav(false)}>Courier Dashboard</Link>}
              {user?.role === 'COURIER_APPLICANT' && <Link href="/courier/application-status" onClick={() => setMobileNav(false)}>Courier Application</Link>}
              {canAccessAdminDashboard && <Link href="/admin/dashboard" onClick={() => setMobileNav(false)}>Admin Dashboard</Link>}
              <button
                style={{ display: 'flex', alignItems: 'center', gap: '10px', padding: '16px 0', width: '100%', textAlign: 'left', background: 'none', border: 0, borderBottom: '1px solid #f0f0f0', cursor: 'pointer', fontSize: '16px', fontWeight: 500, color: '#ff6161' }}
                onClick={() => { setMobileNav(false); handleLogout(); }}
              >
                <LogOut size={18} /> Sign out
              </button>
            </>
          ) : (
            <>
              <Link href="/login" onClick={() => setMobileNav(false)} style={{ color: 'var(--fk-blue)', fontWeight: 600 }}>Sign in</Link>
              <Link href="/courier/login" onClick={() => setMobileNav(false)} style={{ display: 'flex', alignItems: 'center', gap: 8 }}><Truck size={16} /> Courier Partner Portal</Link>
            </>
          )}
        </div>
      )}

      <style jsx>{`
        @keyframes fade-down {
          from { opacity: 0; transform: translateY(-8px); }
          to { opacity: 1; transform: translateY(0); }
        }
      `}</style>
    </>
  );
}
