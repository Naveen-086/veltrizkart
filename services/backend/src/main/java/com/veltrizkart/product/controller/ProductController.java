package com.veltrizkart.product.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.product.dto.ProductRequest;
import com.veltrizkart.product.dto.ProductResponse;
import com.veltrizkart.product.service.ProductService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getApprovedProducts() {
        return ResponseEntity.ok(productService.getApprovedProducts());
    }

    @GetMapping("/detail/{slug}")
    public ResponseEntity<ProductResponse> getApprovedProduct(@PathVariable String slug) {
        return ResponseEntity.ok(productService.getApprovedProduct(slug));
    }

    @GetMapping("/seller")
    public ResponseEntity<List<ProductResponse>> getSellerProducts(Authentication authentication) {
        return ResponseEntity.ok(productService.getSellerProducts(authentication.getName()));
    }

    @PostMapping("/seller")
    public ResponseEntity<ProductResponse> create(
            Authentication authentication,
            @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(201)
                .body(productService.create(authentication.getName(), request));
    }

    @PutMapping("/seller/{id}")
    public ResponseEntity<ProductResponse> update(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(
                productService.update(authentication.getName(), id, request));
    }

    @PutMapping("/seller/{id}/suspend")
    public ResponseEntity<ProductResponse> suspend(
            Authentication authentication,
            @PathVariable Long id) {
        return ResponseEntity.ok(productService.suspendProduct(authentication.getName(), id));
    }

    @PutMapping("/seller/{id}/activate")
    public ResponseEntity<ProductResponse> activate(
            Authentication authentication,
            @PathVariable Long id) {
        return ResponseEntity.ok(productService.activateProduct(authentication.getName(), id));
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/seller/{id}")
    public ResponseEntity<Void> delete(
            Authentication authentication,
            @PathVariable Long id) {
        productService.deleteProduct(authentication.getName(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/admin/pending")
    public ResponseEntity<List<ProductResponse>> getPendingProducts() {
        return ResponseEntity.ok(productService.getPendingProducts());
    }

    @GetMapping("/admin")
    public ResponseEntity<List<ProductResponse>> getAllProductsForAdmin() {
        return ResponseEntity.ok(productService.getAllProductsForAdmin());
    }

    @PostMapping("/admin/{id}/approve")
    public ResponseEntity<ProductResponse> approve(@PathVariable Long id) {
        return ResponseEntity.ok(productService.approve(id));
    }

    @PostMapping("/admin/{id}/reject")
    public ResponseEntity<ProductResponse> reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectProductRequest request) {
        return ResponseEntity.ok(productService.reject(id, request.rejectionReason()));
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/admin/{id}")
    public ResponseEntity<Void> deleteByAdmin(@PathVariable Long id) {
        productService.deleteProductByAdmin(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/admin/{id}/suspend")
    public ResponseEntity<ProductResponse> suspendByAdmin(@PathVariable Long id) {
        return ResponseEntity.ok(productService.suspendProductByAdmin(id));
    }

    @PutMapping("/admin/{id}/activate")
    public ResponseEntity<ProductResponse> activateByAdmin(@PathVariable Long id) {
        return ResponseEntity.ok(productService.activateProductByAdmin(id));
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/admin/{id}/hard")
    public ResponseEntity<Void> hardDeleteByAdmin(@PathVariable Long id) {
        productService.hardDeleteProductByAdmin(id);
        return ResponseEntity.noContent().build();
    }

    public record RejectProductRequest(@NotBlank String rejectionReason) {
    }
}
