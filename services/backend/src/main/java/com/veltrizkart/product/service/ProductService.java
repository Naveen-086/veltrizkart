package com.veltrizkart.product.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.category.entity.Category;
import com.veltrizkart.category.repository.CategoryRepository;
import com.veltrizkart.product.dto.ProductRequest;
import com.veltrizkart.product.dto.ProductResponse;
import com.veltrizkart.product.entity.Product;
import com.veltrizkart.product.entity.Product.ProductStatus;
import com.veltrizkart.product.image.entity.ProductImage.ImageStatus;
import com.veltrizkart.product.image.repository.ProductImageRepository;
import com.veltrizkart.product.repository.ProductRepository;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.entity.Seller.SellerStatus;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;
import com.veltrizkart.notification.service.NotificationService;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final SellerRepository sellerRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ProductImageRepository productImageRepository;
    private final NotificationService notificationService;

    public ProductService(ProductRepository productRepository,
            SellerRepository sellerRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository,
            ProductImageRepository productImageRepository,
            NotificationService notificationService) {
        this.productRepository = productRepository;
        this.sellerRepository = sellerRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.productImageRepository = productImageRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getApprovedProducts() {
        return productRepository
                .findByStatusAndActiveTrueOrderByCreatedAtDesc(ProductStatus.APPROVED)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getApprovedProduct(String slug) {
        Product product = productRepository.findBySlugAndStatusAndActiveTrue(slug, ProductStatus.APPROVED)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getSellerProducts(String email) {
        Seller seller = getActiveSeller(email);
        return productRepository.findBySellerIdOrderByCreatedAtDesc(seller.getId())
                .stream().map(this::toResponse).toList();
    }

    public ProductResponse create(String email, ProductRequest request) {
        Seller seller = getActiveSeller(email);
        if (productRepository.existsBySlug(request.getSlug())) {
            throw new IllegalStateException("Product slug already exists");
        }

        Product product = new Product();
        product.setSeller(seller);
        apply(product, request);
        product.setStatus(ProductStatus.SUBMITTED_FOR_REVIEW);
        product.setActive(true);
        Product saved = productRepository.save(product);
        ProductResponse response = toResponse(saved);
        notificationService.productSubmitted(saved);
        return response;
    }

    public ProductResponse update(String email, Long id, ProductRequest request) {
        Seller seller = getActiveSeller(email);
        Product product = productRepository.findByIdAndSellerId(id, seller.getId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        if (productRepository.existsBySlugAndIdNot(request.getSlug(), id)) {
            throw new IllegalStateException("Product slug already exists");
        }

        apply(product, request);
        product.setStatus(ProductStatus.SUBMITTED_FOR_REVIEW);
        product.setRejectionReason(null);
        Product saved = productRepository.save(product);
        ProductResponse response = toResponse(saved);
        notificationService.productSubmitted(saved);
        return response;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getPendingProducts() {
        return productRepository.findByStatusOrderByCreatedAtDesc(ProductStatus.SUBMITTED_FOR_REVIEW)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProductsForAdmin() {
        return productRepository.findAll()
                .stream()
                .sorted(java.util.Comparator.comparing(Product::getCreatedAt).reversed())
                .map(this::toResponse)
                .toList();
    }

    public ProductResponse approve(Long id) {
        Product product = getProduct(id);
        product.setStatus(ProductStatus.APPROVED);
        product.setActive(true);
        product.setRejectionReason(null);
        Product saved = productRepository.save(product);
        ProductResponse response = toResponse(saved);
        notificationService.productReviewed(saved, true, null);
        return response;
    }

    public ProductResponse reject(Long id, String reason) {
        Product product = getProduct(id);
        product.setStatus(ProductStatus.REJECTED);
        product.setActive(false);
        product.setRejectionReason(reason);
        Product saved = productRepository.save(product);
        ProductResponse response = toResponse(saved);
        notificationService.productReviewed(saved, false, reason);
        return response;
    }

    private void apply(Product product, ProductRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));
        if (!category.isActive()) {
            throw new IllegalStateException("Category is inactive");
        }
        product.setCategory(category);
        product.setName(request.getName());
        product.setSlug(request.getSlug());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setQuantity(request.getQuantity());
    }

    public void deleteProduct(String email, Long id) {
        Seller seller = getActiveSeller(email);
        Product product = productRepository.findByIdAndSellerId(id, seller.getId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        
        // Hard soft-delete — marks as inactive permanently
        product.setActive(false);
        product.setStatus(ProductStatus.REJECTED);
        productRepository.save(product);
    }

    public ProductResponse suspendProduct(String email, Long id) {
        Seller seller = getActiveSeller(email);
        Product product = productRepository.findByIdAndSellerId(id, seller.getId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        product.setActive(false);
        return toResponse(productRepository.save(product));
    }

    public ProductResponse activateProduct(String email, Long id) {
        Seller seller = getActiveSeller(email);
        Product product = productRepository.findByIdAndSellerId(id, seller.getId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        if (product.getStatus() != ProductStatus.APPROVED) {
            throw new IllegalStateException("Only approved products can be activated. Resubmit for review first.");
        }
        product.setActive(true);
        return toResponse(productRepository.save(product));
    }

    public void deleteProductByAdmin(Long id) {
        Product product = getProduct(id);
        
        // Soft delete
        product.setActive(false);
        productRepository.save(product);
    }

    public ProductResponse suspendProductByAdmin(Long id) {
        Product product = getProduct(id);
        product.setActive(false);
        return toResponse(productRepository.save(product));
    }

    public ProductResponse activateProductByAdmin(Long id) {
        Product product = getProduct(id);
        product.setActive(true);
        return toResponse(productRepository.save(product));
    }

    public void hardDeleteProductByAdmin(Long id) {
        Product product = getProduct(id);
        productRepository.delete(product);
    }

    private Seller getActiveSeller(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Seller seller = sellerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalStateException("Seller account not found"));
        if (seller.getStatus() != SellerStatus.ACTIVE) {
            throw new IllegalStateException("Seller account is not active");
        }
        return seller;
    }

    private Product getProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSeller().getId(),
                product.getCategory().getId(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getPrice(),
                product.getStatus(),
                product.isActive(),
                product.getQuantity(),
                productImageRepository.findByProductIdAndStatusOrderByCreatedAtAsc(product.getId(), ImageStatus.VERIFIED)
                    .stream()
                    .map(image -> image.getMarketplaceUrl() != null && !image.getMarketplaceUrl().isBlank()
                        ? image.getMarketplaceUrl()
                        : image.getOriginalUrl())
                    .toList(),
                product.getRejectionReason(),
                product.getCreatedAt(),
                product.getUpdatedAt(),
                product.getCategory().getName(),
                product.getSeller().getShopName()
        );
    }
}
