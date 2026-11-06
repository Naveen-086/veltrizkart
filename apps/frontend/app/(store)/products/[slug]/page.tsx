'use client';

import { useEffect, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import { ShoppingCart, Minus, Plus, Star, ArrowRight, Truck, RotateCcw, Shield, Zap, Tag, Heart, Package, BadgeCheck } from 'lucide-react';
import { api } from '@/lib/api';
import type { Product, Review } from '@/types';
import { formatPrice } from '@/lib/format';
import { useAppDispatch } from '@/store/hooks';
import { addToCart } from '@/store/appSlice';
import Link from 'next/link';
import { useAppFeedback } from '@/lib/app-feedback';

export default function ProductDetailPage() {
  const params = useParams();
  const slug = params.slug as string;
  const [product, setProduct] = useState<Product | null>(null);
  const [reviews, setReviews] = useState<Review[]>([]);
  const [signedIn, setSignedIn] = useState(false);
  const [reviewAccess, setReviewAccess] = useState<{ eligible: boolean; review: Review | null } | null>(null);
  const [reviewForm, setReviewForm] = useState({ rating: 5, comment: '' });
  const [reviewError, setReviewError] = useState('');
  const [reviewMessage, setReviewMessage] = useState('');
  const [savingReview, setSavingReview] = useState(false);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [quantity, setQuantity] = useState(1);
  const [activeImage, setActiveImage] = useState(0);
  const [liked, setLiked] = useState(false);
  const dispatch = useAppDispatch();
  const feedback = useAppFeedback();
  const router = useRouter();

  useEffect(() => {
    let active = true;
    setLoading(true);
    setLoadError('');
    api.products.getBySlug(slug).then((res) => {
      if (!active) return;
      setProduct(res.data);
      setLoading(false);
      if (res.data?.id) {
        api.products.getReviews(res.data.id)
          .then((r) => { if (active) setReviews(r.data ?? []); })
          .catch((error) => { if (active) setReviewError(error instanceof Error ? error.message : 'Could not load reviews.'); });
        api.auth.getSession().then(async (session) => {
          if (!active) return;
          setSignedIn(Boolean(session));
          if (!session) return;
          try {
            const response = await api.products.getMyReview(res.data.id);
            if (!active) return;
            setReviewAccess(response.data);
            if (response.data.review) {
              setReviewForm({ rating: response.data.review.rating, comment: response.data.review.comment });
            }
          } catch (error) {
            if (active) setReviewError(error instanceof Error ? error.message : 'Could not check review access.');
          }
        }).catch((error) => {
          if (active) setReviewError(error instanceof Error ? error.message : 'Could not check review access.');
        });
      }
    }).catch((error) => {
      if (active) {
        setProduct(null);
        setLoadError(error instanceof Error ? error.message : 'Could not load this product.');
        setLoading(false);
      }
    });
    return () => { active = false; };
  }, [slug]);

  const handleSubmitReview = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!product || !reviewAccess?.eligible || !reviewForm.comment.trim()) return;
    setSavingReview(true);
    setReviewError('');
    setReviewMessage('');
    try {
      let savedReview: Review;
      if (reviewAccess.review) {
        const response = await api.products.updateReview(product.id, reviewAccess.review.id, reviewForm);
        savedReview = response.data;
      } else {
        const response = await api.products.addReview(product.id, reviewForm);
        savedReview = response.data;
      }
      setReviewAccess(current => current ? { ...current, review: savedReview } : { eligible: true, review: savedReview });
      setReviewMessage('Your review was submitted and will appear after admin approval.');
    } catch (error) {
      setReviewError(error instanceof Error ? error.message : 'Could not save your review.');
    } finally {
      setSavingReview(false);
    }
  };

  if (loading) return (
    <div className="section" style={{ padding: '20px' }}>
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '32px', background: '#fff', borderRadius: '6px', boxShadow: '0 2px 4px rgba(0,0,0,.08)', padding: '24px' }}>
        <div className="skeleton-image" style={{ aspectRatio: '1', borderRadius: '4px' }}></div>
        <div>
          <div className="skeleton-line" style={{ width: '40%', height: '16px' }}></div>
          <div className="skeleton-line" style={{ width: '80%', height: '24px' }}></div>
          <div className="skeleton-line" style={{ width: '30%', height: '32px' }}></div>
          <div className="skeleton-line" style={{ width: '100%', height: '60px', marginTop: '20px' }}></div>
        </div>
      </div>
    </div>
  );

  if (!product) return (
    <div className="section">
      <div className="empty-state">
        <Package size={40} />
        <p>{loadError || 'Product not found'}</p>
        {loadError && <button className="primary-button" onClick={() => window.location.reload()}>Try again</button>}
        <Link href="/products" className="primary-button" style={{ marginTop: '8px' }}>Back to Shop <ArrowRight size={14} /></Link>
      </div>
    </div>
  );

  const discount = product.compareAtPrice ? Math.round(((product.compareAtPrice - product.price) / product.compareAtPrice) * 100) : 0;

  const handleAddToCart = () => {
    dispatch(addToCart({ product, quantity }));
    feedback.cartAdded(product);
  };

  const handleBuyNow = () => {
    dispatch(addToCart({ product, quantity }));
    router.push('/checkout');
  };

  return (
    <>
      <section className="product-detail">
        {/* Gallery */}
        <div className="product-gallery">
          <div className="gallery-main" style={{ position: 'relative' }}>
            {product.images.length ? (
              <img src={product.images[activeImage]?.url ?? product.images[0].url} alt={product.name} />
            ) : (
              <div className="gallery-placeholder"><Package size={48} /><span>No product photo</span></div>
            )}
            <button
              onClick={() => setLiked(v => !v)}
              style={{
                position: 'absolute', top: '16px', right: '16px',
                background: '#fff', border: 0, borderRadius: '50%', width: '40px', height: '40px',
                display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer',
                boxShadow: '0 2px 8px rgba(0,0,0,.1)', transition: 'transform .2s',
                color: liked ? '#ff6161' : '#bdbdbd',
              }}
              onMouseEnter={(e) => e.currentTarget.style.transform = 'scale(1.1)'}
              onMouseLeave={(e) => e.currentTarget.style.transform = 'scale(1)'}
              aria-label="Add to wishlist"
            >
              <Heart size={20} fill={liked ? 'currentColor' : 'none'} />
            </button>
          </div>
          {product.images.length > 1 && (
            <div className="gallery-thumbs">
              {product.images.map((img, i) => (
                <button key={img.id} className={i === activeImage ? 'active' : ''} onClick={() => setActiveImage(i)}>
                  <img src={img.url} alt="" />
                </button>
              ))}
            </div>
          )}
        </div>

        {/* Product Info */}
        <div className="product-detail-info">
          <p className="eyebrow">{product.categoryName}</p>
          <h1>{product.name}</h1>
          {product.isApproved && (
            <span className="verified-product-badge"><BadgeCheck size={16} /> Verified by VeltrizKart</span>
          )}

          {product.rating > 0 && (
            <div className="rating-row">
              <div style={{
                display: 'inline-flex', alignItems: 'center', gap: '4px',
                background: 'var(--fk-blue)', color: '#fff', borderRadius: '3px',
                padding: '3px 8px', fontSize: '13px', fontWeight: 700,
              }}>
                {product.rating} <Star size={12} fill="#fff" />
              </div>
              <span style={{ color: '#878787', fontSize: '14px' }}>{product.reviewCount} Ratings & Reviews</span>
            </div>
          )}

          <div className="price-row">
            <span className="current-price">{formatPrice(product.price)}</span>
            {product.compareAtPrice && <del style={{ fontSize: '18px' }}>{formatPrice(product.compareAtPrice)}</del>}
            {discount > 0 && <span style={{ color: 'var(--fk-blue)', fontSize: '16px', fontWeight: 600 }}>{discount}% off</span>}
          </div>

          <p className="product-description">{product.description}</p>

          {/* <div className="stock-info">
            {product.stock > 0 ? (
              <>
                <span className="stock-dot" />
                <span style={{ color: 'var(--fk-blue)', fontWeight: 600 }}>In Stock</span>
                <span style={{ color: '#878787', fontWeight: 400 }}>— {product.stock} available</span>
              </>
            ) : (
              <>
                <span className="stock-dot out" />
                <span style={{ color: '#ff6161', fontWeight: 600 }}>Currently Unavailable</span>
              </>
            )}
          </div> */}

          {product.stock > 0 && (
            <div className="purchase-row">
              <div className="quantity-selector">
                <button onClick={() => setQuantity(Math.max(1, quantity - 1))} aria-label="Decrease"><Minus size={16} /></button>
                <span>{quantity}</span>
                <button onClick={() => setQuantity(Math.min(product.stock, quantity + 1))} aria-label="Increase"><Plus size={16} /></button>
              </div>
              <button
                className="primary-button add-to-cart-btn"
                onClick={handleAddToCart}
                style={{ flex: 1, justifyContent: 'center', fontSize: '15px' }}
              >
                <ShoppingCart size={18} />
                Add to Cart
              </button>
              <button
                className="primary-button"
                onClick={handleBuyNow}
                style={{
                  background: 'var(--grad-orange)',
                  boxShadow: '0 4px 14px hsla(25, 95%, 53%, 0.35)',
                  justifyContent: 'center',
                  fontSize: '15px',
                  flex: 1,
                }}
              >
                <Zap size={18} />
                Buy Now
              </button>
            </div>
          )}

          <div className="trust-icons" style={{ flexDirection: 'row', gap: '12px' }}>
            <div><RotateCcw size={16} /> 7-day returns</div>
            <div><Shield size={16} /> Secure checkout</div>
          </div>

          {product.sellerName && (
            <p className="seller-info">Sold by <strong>{product.sellerName}</strong></p>
          )}
        </div>
      </section>

      {/* Reviews Section */}
      <section style={{
        background: '#fff', borderRadius: '4px', boxShadow: '0 2px 4px rgba(0,0,0,.08)',
        margin: '0 auto 16px', maxWidth: '1400px', padding: '24px',
      }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '16px' }}>
          <h2 style={{ fontSize: '20px', fontWeight: 600, margin: 0 }}>Ratings & Reviews</h2>
          <span style={{ color: '#878787', fontSize: '13px' }}>{reviews.length} reviews</span>
        </div>
        {!signedIn ? (
          <p style={{ color: '#6b7280', marginBottom: 20 }}>
            <Link href={`/login?redirect=${encodeURIComponent(`/products/${product.slug}`)}`} style={{ color: 'var(--fk-blue)', fontWeight: 600 }}>Sign in</Link> to write a review.
          </p>
        ) : reviewAccess?.eligible ? (
          <form onSubmit={handleSubmitReview} className="product-review-form">
            <h3>{reviewAccess.review ? 'Edit your review' : 'Write a review'}</h3>
            <label htmlFor="review-rating">Your rating</label>
            <select id="review-rating" value={reviewForm.rating} onChange={event => setReviewForm(current => ({ ...current, rating: Number(event.target.value) }))}>
              {[5, 4, 3, 2, 1].map(rating => <option key={rating} value={rating}>{rating} star{rating > 1 ? 's' : ''}</option>)}
            </select>
            <label htmlFor="review-comment">Your review</label>
            <textarea id="review-comment" value={reviewForm.comment} onChange={event => setReviewForm(current => ({ ...current, comment: event.target.value }))} maxLength={2000} required rows={4} />
            <button className="primary-button" type="submit" disabled={savingReview || !reviewForm.comment.trim()}>
              {savingReview ? 'Saving...' : reviewAccess.review ? 'Update review' : 'Submit review'}
            </button>
          </form>
        ) : signedIn && reviewAccess ? (
          <p style={{ color: '#6b7280', marginBottom: 20 }}>Reviews are available to customers after their order has been delivered.</p>
        ) : null}
        {reviewMessage && <p role="status" style={{ color: '#166534', marginBottom: 16 }}>{reviewMessage}</p>}
        {reviewError && <p role="alert" style={{ color: '#b91c1c', marginBottom: 16 }}>{reviewError}</p>}
        {reviews.length === 0 ? (
          <div className="empty-state" style={{ boxShadow: 'none', background: '#fafafa' }}>
            <Star size={28} style={{ color: '#bdbdbd' }} />
            <p style={{ fontSize: '16px' }}>No reviews yet</p>
            <span style={{ color: '#878787', fontSize: '14px' }}>Be the first to share your thoughts</span>
          </div>
        ) : (
          <div className="reviews-list">
            {reviews.map((review) => (
              <div key={review.id} className="review-card">
                <div className="review-header">
                  <div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '6px' }}>
                      <div style={{
                        display: 'inline-flex', alignItems: 'center', gap: '3px',
                        background: 'var(--fk-blue)', color: '#fff', borderRadius: '3px',
                        padding: '2px 6px', fontSize: '12px', fontWeight: 600,
                      }}>
                        {review.rating} <Star size={10} fill="#fff" />
                      </div>
                    </div>
                    <p>{review.comment}</p>
                  </div>
                  <div style={{ textAlign: 'right' }}>
                    <strong style={{ fontSize: '13px', color: '#212121' }}>{review.userName}</strong>
                    <div className="review-date">{new Date(review.createdAt).toLocaleDateString('en-IN')}</div>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </>
  );
}
