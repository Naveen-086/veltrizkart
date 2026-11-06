package com.veltrizkart.product.review.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.veltrizkart.order.entity.Order.OrderStatus;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.product.entity.Product;
import com.veltrizkart.product.repository.ProductRepository;
import com.veltrizkart.product.review.dto.ProductReviewRequest;
import com.veltrizkart.product.review.entity.ProductReview;
import com.veltrizkart.product.review.entity.ProductReview.ModerationStatus;
import com.veltrizkart.product.review.repository.ProductReviewRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ProductReviewServiceTest {

    @Mock
    private ProductReviewRepository reviewRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    private ProductReviewService service;

    @BeforeEach
    void setUp() {
        service = new ProductReviewService(
                reviewRepository, productRepository, userRepository, orderItemRepository);
    }

    @Test
    void publicProductReviewQueryReturnsOnlyApprovedReviews() {
        when(reviewRepository.findByProductIdAndModerationStatusOrderByCreatedAtDesc(
                17L, ModerationStatus.APPROVED)).thenReturn(List.of());

        assertTrue(service.getForProduct(17L).isEmpty());

        verify(reviewRepository).findByProductIdAndModerationStatusOrderByCreatedAtDesc(
                17L, ModerationStatus.APPROVED);
    }

    @Test
    void newReviewIsPendingUntilAdminApproval() {
        User user = new User();
        user.setEmail("customer@example.com");
        user.setFirstName("Customer");
        Product product = new Product();
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(productRepository.findByIdAndStatusAndActiveTrue(17L, Product.ProductStatus.APPROVED))
                .thenReturn(Optional.of(product));
        when(orderItemRepository.existsByProductIdAndOrderUserIdAndOrderStatus(
                17L, null, OrderStatus.DELIVERED)).thenReturn(true);
        when(reviewRepository.existsByProductIdAndUserId(17L, null)).thenReturn(false);
        when(reviewRepository.save(any(ProductReview.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create("customer@example.com", 17L, new ProductReviewRequest(5, "Excellent"));

        ArgumentCaptor<ProductReview> reviewCaptor = ArgumentCaptor.forClass(ProductReview.class);
        verify(reviewRepository).save(reviewCaptor.capture());
        assertEquals(ModerationStatus.PENDING, reviewCaptor.getValue().getModerationStatus());
        assertEquals(ModerationStatus.PENDING, response.moderationStatus());
    }

    @Test
    void adminApprovalChangesPendingReviewToApproved() {
        User user = new User();
        user.setFirstName("Customer");
        Product product = new Product();
        ProductReview review = new ProductReview();
        review.setUser(user);
        review.setProduct(product);
        review.setRating(4);
        review.setBody("Good");
        review.setModerationStatus(ModerationStatus.PENDING);
        when(reviewRepository.findById(3L)).thenReturn(Optional.of(review));
        when(reviewRepository.save(review)).thenReturn(review);

        var response = service.moderate(3L, ModerationStatus.APPROVED);

        assertEquals(ModerationStatus.APPROVED, response.review().moderationStatus());
    }
}
