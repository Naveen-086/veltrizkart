'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { UserRound, MapPin, Package, LogOut } from 'lucide-react';
import { useAppDispatch } from '@/store/hooks';
import { logout } from '@/store/appSlice';
import { useRouter } from 'next/navigation';
import { api } from '@/lib/api';

const navItems = [
  { href: '/account/profile', label: 'Profile', icon: UserRound },
  { href: '/account/addresses', label: 'Addresses', icon: MapPin },
  { href: '/orders', label: 'Orders', icon: Package },
];

export default function AccountLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const dispatch = useAppDispatch();
  const router = useRouter();

  const handleLogout = async () => { await api.auth.signOut(); dispatch(logout()); router.push('/'); };

  return (
    <section className="section account-section">
      <div className="account-layout">
        <aside className="account-sidebar">
          <h2>Account</h2>
          <nav>
            {navItems.map((item) => {
              const active = pathname === item.href;
              return <Link key={item.href} href={item.href} className={`account-nav-item ${active ? 'active' : ''}`}><item.icon size={18} /> {item.label}</Link>;
            })}
          </nav>
          <button className="account-nav-item logout" onClick={handleLogout}><LogOut size={18} /> Sign out</button>
        </aside>
        <div className="account-content">{children}</div>
      </div>
    </section>
  );
}
