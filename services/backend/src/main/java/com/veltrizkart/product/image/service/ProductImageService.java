package com.veltrizkart.product.image.service;

import java.util.List;
import java.io.IOException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.veltrizkart.product.entity.Product;
import com.veltrizkart.product.image.dto.ProductImageRequest;
import com.veltrizkart.product.image.dto.ProductImageResponse;
import com.veltrizkart.product.image.dto.ProductImageReviewRequest;
import com.veltrizkart.product.image.entity.ProductImage;
import com.veltrizkart.product.image.entity.ProductImage.ImageStatus;
import com.veltrizkart.product.image.repository.ProductImageRepository;
import com.veltrizkart.product.repository.ProductRepository;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.user.repository.UserRepository;
import com.veltrizkart.notification.service.NotificationService;

@Service
@Transactional
public class ProductImageService {

    private final ProductImageRepository imageRepository;
    private final ProductRepository productRepository;
    private final SellerRepository sellerRepository;
    private final UserRepository userRepository;
    private final ProductImageStorage imageStorage;
    private final NotificationService notificationService;

    public ProductImageService(ProductImageRepository imageRepository,
            ProductRepository productRepository,
            SellerRepository sellerRepository,
            UserRepository userRepository,
            ProductImageStorage imageStorage,
            NotificationService notificationService) {
        this.imageRepository = imageRepository;
        this.productRepository = productRepository;
        this.sellerRepository = sellerRepository;
        this.userRepository = userRepository;
        this.imageStorage = imageStorage;
        this.notificationService = notificationService;
    }

    public ProductImageResponse add(String email, Long productId, ProductImageRequest request) {
        Product product = productRepository.findByIdAndSellerId(productId, findSellerId(email))
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setOriginalUrl(request.originalUrl());
        ProductImage saved = imageRepository.save(image);
        notificationService.imageSubmitted(saved);
        return toResponse(saved);
    }

    public ProductImageResponse upload(String email, Long productId, MultipartFile file) throws IOException {
        Product product = productRepository.findByIdAndSellerId(productId, findSellerId(email))
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        String imageUrl = imageStorage.save(file);
        try {
            ProductImage image = new ProductImage();
            image.setProduct(product);
            image.setOriginalUrl(imageUrl);
            ProductImage saved = imageRepository.save(image);
            notificationService.imageSubmitted(saved);
            return toResponse(saved);
        } catch (RuntimeException exception) {
            try {
                imageStorage.delete(imageUrl);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<ProductImageResponse> getForSeller(String email, Long productId) {
        productRepository.findByIdAndSellerId(productId, findSellerId(email))
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        return imageRepository.findByProductIdOrderByCreatedAtAsc(productId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductImageResponse> getPending() {
        return imageRepository.findByStatusOrderByCreatedAtAsc(ImageStatus.UNDER_REVIEW)
                .stream().map(this::toResponse).toList();
    }

    public ProductImageResponse verify(Long id, ProductImageReviewRequest request) {
        ProductImage image = getImage(id);
        image.setStatus(ImageStatus.VERIFIED);
        image.setMarketplaceUrl(request.marketplaceUrl());
        image.setRejectionReason(null);
        ProductImage saved = imageRepository.save(image);
        notificationService.imageReviewed(saved, true, null);
        return toResponse(saved);
    }

    public ProductImageResponse reject(Long id, ProductImageReviewRequest request) {
        ProductImage image = getImage(id);
        if (request.rejectionReason() == null || request.rejectionReason().isBlank()) {
            throw new IllegalArgumentException("Rejection reason is required");
        }
        image.setStatus(ImageStatus.REJECTED);
        image.setRejectionReason(request.rejectionReason());
        ProductImage saved = imageRepository.save(image);
        notificationService.imageReviewed(saved, false, request.rejectionReason());
        return toResponse(saved);
    }

    public void deleteImageByAdmin(Long id) {
        ProductImage image = getImage(id);
        imageRepository.delete(image);
    }

    /**
     * Admin can add images directly — immediately set to VERIFIED so they
     * appear on the product page straight away.
     */
    public ProductImageResponse addByAdmin(Long productId, ProductImageRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setOriginalUrl(request.originalUrl());
        // Auto-verify: use marketplaceUrl if provided, otherwise fall back to originalUrl
        image.setMarketplaceUrl(request.originalUrl());
        image.setStatus(ImageStatus.VERIFIED);
        return toResponse(imageRepository.save(image));
    }

    private Long findSellerId(String email) {
        Long userId = userRepository.findByEmail(email)
            .orElseThrow(() -> new IllegalArgumentException("User not found"))
            .getId();
        return sellerRepository.findByUserId(userId)
            .orElseThrow(() -> new IllegalStateException("Seller account not found"))
            .getId();
    }

    private ProductImage getImage(Long id) {
        return imageRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product image not found"));
    }

    private ProductImageResponse toResponse(ProductImage image) {
        Product product = image.getProduct();
        var seller = product.getSeller();
        return new ProductImageResponse(
                image.getId(), product.getId(), image.getOriginalUrl(),
                image.getMarketplaceUrl(), image.getStatus(), image.getRejectionReason(),
                image.getCreatedAt(), image.getUpdatedAt(), product.getName(),
                seller.getShopName(), seller.getContactPerson(), seller.getBusinessEmail());
    }
}
