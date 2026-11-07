package com.veltrizkart.product.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.veltrizkart.category.entity.Category;
import com.veltrizkart.category.repository.CategoryRepository;
import com.veltrizkart.product.dto.ProductRequest;
import com.veltrizkart.product.dto.ProductResponse;
import com.veltrizkart.product.entity.Product;
import com.veltrizkart.product.entity.Product.ProductStatus;
import com.veltrizkart.product.image.entity.ProductImage;
import com.veltrizkart.product.image.entity.ProductImage.ImageStatus;
import com.veltrizkart.product.repository.ProductRepository;
import com.veltrizkart.product.image.service.ProductImageStorage;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;
import com.veltrizkart.notification.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private SellerRepository sellerRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private com.veltrizkart.product.image.repository.ProductImageRepository productImageRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private ProductImageStorage productImageStorage;

    private ProductService service;
    private User sellerUser;
    private Seller seller;
    private Category category;

    @BeforeEach
    void setUp() {
        service = new ProductService(
                productRepository,
                sellerRepository,
                categoryRepository,
                userRepository,
                productImageRepository,
                productImageStorage,
                notificationService
        );
        lenient().when(productImageRepository.findByProductIdAndStatusOrderByCreatedAtAsc(
                nullable(Long.class), eq(ImageStatus.VERIFIED))).thenReturn(List.of());
        lenient().when(productImageRepository.findByProductIdInAndStatusOrderByCreatedAtAsc(
                anyCollection(), eq(ImageStatus.VERIFIED))).thenReturn(List.of());

        sellerUser = spy(new User());
        lenient().when(sellerUser.getId()).thenReturn(7L);
        sellerUser.setEmail("seller@example.com");

        seller = spy(new Seller());
        lenient().when(seller.getId()).thenReturn(11L);
        seller.setUser(sellerUser);

        category = spy(new Category());
        lenient().when(category.getId()).thenReturn(3L);
        category.setName("Electronics");
        category.setSlug("electronics");
        category.setActive(true);
    }

    @Test
    void createProductStartsSubmittedForReviewAndBelongsToAuthenticatedSeller() {
        stubActiveSeller();
        when(productRepository.existsBySlug("phone")).thenReturn(false);
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = service.create("seller@example.com", request());

        assertEquals(ProductStatus.SUBMITTED_FOR_REVIEW, response.status());
        assertEquals(11L, response.sellerId());
        assertEquals(3L, response.categoryId());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void retryCreateReturnsExistingProductForSameSeller() {
        stubActiveSeller();
        Product existing = new Product();
        existing.setSeller(seller);
        existing.setCategory(category);
        existing.setName("Phone");
        existing.setSlug("phone");
        existing.setDescription("Phone");
        existing.setPrice(BigDecimal.valueOf(1000));
        existing.setQuantity(1);
        existing.setStatus(ProductStatus.SUBMITTED_FOR_REVIEW);
        existing.setActive(true);
        when(productRepository.existsBySlug("phone")).thenReturn(true);
        when(productRepository.findBySlugAndSellerId("phone", 11L))
                .thenReturn(Optional.of(existing));

        ProductResponse response = service.create("seller@example.com", request());

        assertEquals(11L, response.sellerId());
    }

    @Test
    void createProductRejectsInactiveSeller() {
        seller.setStatus(Seller.SellerStatus.SUSPENDED);
        stubActiveSeller();

        assertThrows(
                IllegalStateException.class,
                () -> service.create("seller@example.com", request())
        );
    }

    @Test
    void createProductRejectsInactiveCategory() {
        stubActiveSeller();
        category.setActive(false);
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(category));

        assertThrows(
                IllegalStateException.class,
                () -> service.create("seller@example.com", request())
        );
    }

    @Test
    void approveProductMakesItPublic() {
        Product product = product(ProductStatus.SUBMITTED_FOR_REVIEW);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        ProductResponse response = service.approve(1L);

        assertEquals(ProductStatus.APPROVED, response.status());
        assertEquals(true, response.active());

        InOrder invocationOrder = inOrder(category, seller, notificationService);
        invocationOrder.verify(category).getName();
        invocationOrder.verify(seller).getShopName();
        invocationOrder.verify(notificationService).productReviewed(product, true, null);
    }

    @Test
    void approvedProductsRequireAtLeastOneVerifiedImage() {
        Product withApprovedImage = product(ProductStatus.APPROVED);
        org.springframework.test.util.ReflectionTestUtils.setField(withApprovedImage, "id", 1L);
        withApprovedImage.setActive(true);
        Product withoutApprovedImage = product(ProductStatus.APPROVED);
        org.springframework.test.util.ReflectionTestUtils.setField(withoutApprovedImage, "id", 2L);
        withoutApprovedImage.setActive(true);
        when(productRepository.findByStatusAndActiveTrueOrderByCreatedAtDesc(ProductStatus.APPROVED))
                .thenReturn(List.of(withApprovedImage, withoutApprovedImage));
        ProductImage verifiedImage = new ProductImage();
        verifiedImage.setProduct(withApprovedImage);
        when(productImageRepository.findByProductIdInAndStatusOrderByCreatedAtAsc(
                List.of(1L, 2L), ImageStatus.VERIFIED)).thenReturn(List.of(verifiedImage));

        List<ProductResponse> visibleProducts = service.getApprovedProducts();

        assertEquals(1, visibleProducts.size());
    }

    @Test
    void rejectProductMakesItInactiveWithReason() {
        Product product = product(ProductStatus.SUBMITTED_FOR_REVIEW);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        ProductResponse response = service.reject(1L, "Insufficient product details");

        assertEquals(ProductStatus.REJECTED, response.status());
        assertEquals(false, response.active());
        assertEquals("Insufficient product details", response.rejectionReason());
    }

    private void stubActiveSeller() {
        when(userRepository.findByEmail("seller@example.com"))
                .thenReturn(Optional.of(sellerUser));
        when(sellerRepository.findByUserId(7L)).thenReturn(Optional.of(seller));
    }

    private ProductRequest request() {
        ProductRequest request = new ProductRequest();
        request.setCategoryId(3L);
        request.setName("Mobile Phone");
        request.setSlug("phone");
        request.setDescription("A phone");
        request.setPrice(new BigDecimal("19999.00"));
        return request;
    }

    private Product product(ProductStatus status) {
        Product product = new Product();
        product.setSeller(seller);
        product.setCategory(category);
        product.setName("Mobile Phone");
        product.setSlug("phone");
        product.setPrice(new BigDecimal("19999.00"));
        product.setStatus(status);
        return product;
    }
}
