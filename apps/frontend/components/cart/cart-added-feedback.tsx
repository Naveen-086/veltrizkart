'use client';

import { useState } from 'react';
import Link from 'next/link';
import Image from 'next/image';
import { ArrowRight, CircleCheck, Package, Plus } from 'lucide-react';
import type { Product } from '@/types';
import { addToCart } from '@/store/appSlice';
import { useAppDispatch, useAppSelector } from '@/store/hooks';

export function CartAddedFeedback({ product }: { product: Product }) {
  const [visible, setVisible] = useState(true);
  const dispatch = useAppDispatch();
  const cartQuantity = useAppSelector((state) =>
    state.app.cart.items.find((item) => item.productId === product.id)?.quantity ?? 0
  );
  const productImage = product.images?.find((image) => image.isPrimary)?.url ?? product.images?.[0]?.url;

  if (!visible) return null;

  return (
    <div className="cart-sticky-action" role="status" aria-live="polite">
      <div className="cart-added-product">
        <span className="cart-added-status"><CircleCheck size={18} /> Added to cart</span>
        <span className="cart-added-thumbnail">
          {productImage ? (
            <Image src={productImage} alt="" width={48} height={48} unoptimized />
          ) : (
            <Package size={22} aria-hidden="true" />
          )}
        </span>
        <span className="cart-added-details">
          <strong>{product.name}</strong>
          <span>In cart: {cartQuantity}</span>
        </span>
      </div>
      <div className="cart-sticky-actions">
        <button className="ghost-button" onClick={() => setVisible(false)}>
          Continue Shopping
        </button>
        <button
          className="ghost-button"
          onClick={() => dispatch(addToCart({ product, quantity: 1 }))}
          disabled={cartQuantity >= product.stock}
        >
          <Plus size={16} /> Add One
        </button>
        <Link href="/cart" className="primary-button">Go to Cart <ArrowRight size={16} /></Link>
      </div>
    </div>
  );
}
