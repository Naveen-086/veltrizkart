package com.veltrizkart.product.image.repository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;

import com.veltrizkart.product.image.entity.ProductImage;
import com.veltrizkart.product.image.entity.ProductImage.ImageStatus;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {
    List<ProductImage> findByProductIdOrderByCreatedAtAsc(Long productId);
    List<ProductImage> findByProductIdAndStatusOrderByCreatedAtAsc(Long productId, ImageStatus status);
    List<ProductImage> findByProductIdInAndStatusOrderByCreatedAtAsc(
            Collection<Long> productIds, ImageStatus status);
    List<ProductImage> findByStatusOrderByCreatedAtAsc(ImageStatus status);
    long countByStatus(ImageStatus status);
    Optional<ProductImage> findByIdAndProductSellerUserEmail(Long id, String email);
}
