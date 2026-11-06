package com.veltrizkart.product.review.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.veltrizkart.order.entity.Order.OrderStatus;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.product.entity.Product;
import com.veltrizkart.product.repository.ProductRepository;
import com.veltrizkart.product.review.dto.ProductReviewRequest;
import com.veltrizkart.product.review.dto.ProductReviewResponse;
import com.veltrizkart.product.review.entity.ProductReview;
import com.veltrizkart.product.review.entity.ProductReview.ModerationStatus;
import com.veltrizkart.product.review.repository.ProductReviewRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;

@Service
@Transactional
public class ProductReviewService {
    private final ProductReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderItemRepository orderItemRepository;
    public ProductReviewService(ProductReviewRepository reviewRepository, ProductRepository productRepository, UserRepository userRepository, OrderItemRepository orderItemRepository) {
        this.reviewRepository = reviewRepository; this.productRepository = productRepository; this.userRepository = userRepository; this.orderItemRepository = orderItemRepository;
    }
    @Transactional(readOnly = true)
    public List<ProductReviewResponse> getForProduct(Long productId) {
        return reviewRepository.findByProductIdAndModerationStatusOrderByCreatedAtDesc(
                productId, ModerationStatus.APPROVED).stream().map(this::toResponse).toList();
    }
    public ProductReviewResponse create(String email, Long productId, ProductReviewRequest request) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
        Product product = productRepository.findByIdAndStatusAndActiveTrue(productId, Product.ProductStatus.APPROVED).orElseThrow(() -> new IllegalArgumentException("Product not found"));
        ensureDeliveredPurchase(productId, user.getId());
        if (reviewRepository.existsByProductIdAndUserId(productId, user.getId())) throw new IllegalStateException("You have already reviewed this product");
        ProductReview review = new ProductReview();
        review.setProduct(product);
        review.setUser(user);
        review.setRating(request.rating());
        review.setBody(request.body().trim());
        review.setModerationStatus(ModerationStatus.PENDING);
        return toResponse(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public ReviewState getMyReview(String email, Long productId) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
        boolean eligible = orderItemRepository.existsByProductIdAndOrderUserIdAndOrderStatus(
            productId, user.getId(), OrderStatus.DELIVERED);
        ProductReviewResponse review = reviewRepository.findByProductIdAndUserId(productId, user.getId())
            .map(this::toResponse)
            .orElse(null);
        return new ReviewState(eligible, review);
    }

    public ProductReviewResponse update(String email, Long productId, Long reviewId, ProductReviewRequest request) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
        ensureDeliveredPurchase(productId, user.getId());
        ProductReview review = reviewRepository.findByIdAndProductIdAndUserId(reviewId, productId, user.getId())
            .orElseThrow(() -> new IllegalArgumentException("Review not found"));
        review.setRating(request.rating());
        review.setBody(request.body().trim());
        review.setModerationStatus(ModerationStatus.PENDING);
        return toResponse(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public List<AdminReviewResponse> getPendingReviews() {
        return reviewRepository.findByModerationStatusOrderByCreatedAtAsc(ModerationStatus.PENDING)
                .stream()
                .map(review -> new AdminReviewResponse(
                        review.getId(),
                        review.getProduct().getId(),
                        review.getProduct().getName(),
                        toResponse(review)))
                .toList();
    }

    public AdminReviewResponse moderate(Long reviewId, ModerationStatus status) {
        if (status == ModerationStatus.PENDING) {
            throw new IllegalArgumentException("A review can only be approved or rejected.");
        }
        ProductReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException("Review not found"));
        if (review.getModerationStatus() != ModerationStatus.PENDING) {
            throw new IllegalStateException("Only pending reviews can be moderated.");
        }
        review.setModerationStatus(status);
        ProductReview savedReview = reviewRepository.save(review);
        return new AdminReviewResponse(
                savedReview.getId(),
                savedReview.getProduct().getId(),
                savedReview.getProduct().getName(),
                toResponse(savedReview));
    }

    private void ensureDeliveredPurchase(Long productId, Long userId) {
        if (!orderItemRepository.existsByProductIdAndOrderUserIdAndOrderStatus(productId, userId, OrderStatus.DELIVERED)) {
            throw new IllegalStateException("Only customers who received this product can review it");
        }
    }

    private ProductReviewResponse toResponse(ProductReview review) {
        String name = review.getUser().getFirstName() + (review.getUser().getLastName() == null ? "" : " " + review.getUser().getLastName());
        return new ProductReviewResponse(review.getId(), name, review.getRating(), review.getBody(),
                review.getCreatedAt(), review.getModerationStatus());
    }

    public record ReviewState(boolean eligible, ProductReviewResponse review) { }
    public record AdminReviewResponse(Long id, Long productId, String productName, ProductReviewResponse review) { }
}