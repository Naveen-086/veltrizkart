import Link from 'next/link';
import { Mail, MapPin, Phone } from 'lucide-react';

export function StoreFooter() {
  return (
    <footer className="footer">
      <div className="footer-brand">
        <Link className="brand" href="/"><img className="brand-logo footer-logo" src="/veltrizkart-logo-main-removebg-preview.png" alt="VeltrizKart" /></Link>
        <p>Connecting customers with verified local shops. Better quality at a fair price.</p>
      </div>
      <div className="footer-links">
        <div><span className="eyebrow">Marketplace</span><Link href="/products">All Products</Link><Link href="/categories">Categories</Link></div>
        <div><span className="eyebrow">Company</span><Link href="/login">Customer Account</Link><Link href="/orders">Order Tracking</Link><Link href="/courier/apply">Courier Partner Portal</Link></div>
        <div className="footer-contact"><span className="eyebrow">Contact</span><a href="mailto:admin@veltrizkart.com"><Mail size={14} /> admin@veltrizkart.com</a><a href="tel:+919677563857"><Phone size={14} /> +91 96775 63857</a><span><MapPin size={14} /> India</span></div>
      </div>
      <div className="footer-bottom">
        <span>© {new Date().getFullYear()} VeltrizKart. All rights reserved.</span>
        <span>Marketplace for local shops</span>
      </div>
    </footer>
  );
}
