package com.veltrizkart.product.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.veltrizkart.product.entity.Product;
import com.veltrizkart.product.entity.Product.ProductStatus;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    List<Product> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
    
    List<Product> findBySellerIdAndActiveTrueOrderByCreatedAtDesc(Long sellerId);

    List<Product> findByStatusAndActiveTrueOrderByCreatedAtDesc(ProductStatus status);

    List<Product> findByStatusOrderByCreatedAtDesc(ProductStatus status);

    Optional<Product> findByIdAndSellerId(Long id, Long sellerId);

    Optional<Product> findBySlugAndSellerId(String slug, Long sellerId);

    Optional<Product> findByIdAndStatusAndActiveTrue(Long id,
            ProductStatus status);

    long countByStatus(ProductStatus status);

    Optional<Product> findBySlugAndStatusAndActiveTrue(String slug, ProductStatus status);

    List<Product> findByCategoryId(Long categoryId);
}
