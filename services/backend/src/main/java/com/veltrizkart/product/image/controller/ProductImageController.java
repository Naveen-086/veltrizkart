package com.veltrizkart.product.image.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.veltrizkart.product.image.dto.ProductImageRequest;
import com.veltrizkart.product.image.dto.ProductImageResponse;
import com.veltrizkart.product.image.dto.ProductImageReviewRequest;
import com.veltrizkart.product.image.service.ProductImageService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/product-images")
public class ProductImageController {

    private final ProductImageService imageService;

    public ProductImageController(ProductImageService imageService) {
        this.imageService = imageService;
    }

    @PostMapping("/seller/{productId}")
    public ResponseEntity<ProductImageResponse> add(
            Authentication authentication,
            @PathVariable Long productId,
            @Valid @RequestBody ProductImageRequest request) {
        return ResponseEntity.status(201)
                .body(imageService.add(authentication.getName(), productId, request));
    }

    @PostMapping("/seller/{productId}/upload")
    public ResponseEntity<ProductImageResponse> upload(
            Authentication authentication,
            @PathVariable Long productId,
            @RequestPart("file") MultipartFile file) throws java.io.IOException {
        return ResponseEntity.status(201)
                .body(imageService.upload(authentication.getName(), productId, file));
    }

    @GetMapping("/seller/{productId}")
    public ResponseEntity<List<ProductImageResponse>> getForSeller(
            Authentication authentication,
            @PathVariable Long productId) {
        return ResponseEntity.ok(imageService.getForSeller(authentication.getName(), productId));
    }

    @GetMapping("/admin/pending")
    public ResponseEntity<List<ProductImageResponse>> getPending() {
        return ResponseEntity.ok(imageService.getPending());
    }

    @PostMapping("/admin/{id}/verify")
    public ResponseEntity<ProductImageResponse> verify(
            @PathVariable Long id,
            @Valid @RequestBody ProductImageReviewRequest request) {
        return ResponseEntity.ok(imageService.verify(id, request));
    }

    @PostMapping("/admin/{id}/reject")
    public ResponseEntity<ProductImageResponse> reject(
            @PathVariable Long id,
            @Valid @RequestBody ProductImageReviewRequest request) {
        return ResponseEntity.ok(imageService.reject(id, request));
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/admin/{id}")
    public ResponseEntity<Void> deleteImageByAdmin(@PathVariable Long id) {
        imageService.deleteImageByAdmin(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Admin direct image upload — image is immediately approved (VERIFIED status)
     * so it shows on the product page without needing a separate approval step.
     */
    @PostMapping("/admin/{productId}")
    public ResponseEntity<ProductImageResponse> addByAdmin(
            @PathVariable Long productId,
            @Valid @RequestBody ProductImageRequest request) {
        return ResponseEntity.status(201)
                .body(imageService.addByAdmin(productId, request));
    }
}
