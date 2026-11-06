package com.veltrizkart.product.image.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.veltrizkart.product.entity.Product;
import com.veltrizkart.product.image.dto.ProductImageRequest;
import com.veltrizkart.product.image.dto.ProductImageResponse;
import com.veltrizkart.product.image.dto.ProductImageReviewRequest;
import com.veltrizkart.product.image.entity.ProductImage;
import com.veltrizkart.product.image.entity.ProductImage.ImageStatus;
import com.veltrizkart.product.image.repository.ProductImageRepository;
import com.veltrizkart.product.repository.ProductRepository;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;
import com.veltrizkart.notification.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class ProductImageServiceTest {

    @Mock
    private ProductImageRepository imageRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private SellerRepository sellerRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductImageStorage imageStorage;

    private ProductImageService service;
    private User user;
    private Seller seller;
    private Product product;

    @BeforeEach
    void setUp() {
        service = new ProductImageService(
                imageRepository,
                productRepository,
                sellerRepository,
                userRepository,
                imageStorage,
                org.mockito.Mockito.mock(NotificationService.class)
        );

        user = spy(new User());
        lenient().when(user.getId()).thenReturn(7L);
        user.setEmail("seller@example.com");

        seller = spy(new Seller());
        lenient().when(seller.getId()).thenReturn(11L);
        seller.setUser(user);

        product = spy(new Product());
        lenient().when(product.getId()).thenReturn(21L);
        product.setSeller(seller);
    }

    @Test
    void addCreatesImageUnderReviewForOwnedProduct() {
        stubSellerAndProduct();
        when(imageRepository.save(any(ProductImage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductImageResponse response = service.add(
                "seller@example.com",
                21L,
                new ProductImageRequest("https://example.com/original.jpg")
        );

        assertEquals(ImageStatus.UNDER_REVIEW, response.status());
        assertEquals("https://example.com/original.jpg", response.originalUrl());
        verify(imageRepository).save(any(ProductImage.class));
    }

    @Test
    void addRejectsProductOwnedByAnotherSeller() {
        stubSellerAndProduct();
        when(productRepository.findByIdAndSellerId(21L, 11L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> service.add(
                        "seller@example.com",
                        21L,
                        new ProductImageRequest("https://example.com/original.jpg")
                )
        );
    }

    @Test
    void uploadStoresGeneratedUrlAsPendingImageForOwnedProduct() throws Exception {
        stubSellerAndProduct();
        MockMultipartFile file = new MockMultipartFile(
                "file", "product.png", "image/png", new byte[] {1});
        when(imageStorage.save(file)).thenReturn("/uploads/products/generated.png");
        when(imageRepository.save(any(ProductImage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductImageResponse response = service.upload("seller@example.com", 21L, file);

        assertEquals(ImageStatus.UNDER_REVIEW, response.status());
        assertEquals("/uploads/products/generated.png", response.originalUrl());
        verify(imageRepository).save(any(ProductImage.class));
    }

    @Test
    void verifyPreservesOriginalAndStoresMarketplaceUrl() {
        ProductImage image = image(ImageStatus.UNDER_REVIEW);
        when(imageRepository.findById(1L)).thenReturn(Optional.of(image));
        when(imageRepository.save(image)).thenReturn(image);

        ProductImageResponse response = service.verify(
                1L,
                new ProductImageReviewRequest("https://example.com/approved.jpg", null)
        );

        assertEquals(ImageStatus.VERIFIED, response.status());
        assertEquals("https://example.com/original.jpg", response.originalUrl());
        assertEquals("https://example.com/approved.jpg", response.marketplaceUrl());
    }

    @Test
    void rejectRequiresReason() {
        ProductImage image = image(ImageStatus.UNDER_REVIEW);
        when(imageRepository.findById(1L)).thenReturn(Optional.of(image));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.reject(1L, new ProductImageReviewRequest(null, " "))
        );
    }

    private void stubSellerAndProduct() {
        when(userRepository.findByEmail("seller@example.com"))
                .thenReturn(Optional.of(user));
        when(sellerRepository.findByUserId(7L)).thenReturn(Optional.of(seller));
        when(productRepository.findByIdAndSellerId(21L, 11L))
                .thenReturn(Optional.of(product));
    }

    private ProductImage image(ImageStatus status) {
        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setOriginalUrl("https://example.com/original.jpg");
        image.setStatus(status);
        return image;
    }
}
