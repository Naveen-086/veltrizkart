package com.veltrizkart.product.image.service;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

@Component
@Primary
@ConditionalOnProperty(name = "app.product-images.storage-provider", havingValue = "s3")
public class S3ProductImageStorage implements ProductImageStorage {

    private static final Logger log = LoggerFactory.getLogger(S3ProductImageStorage.class);
    private static final String IMAGE_PREFIX = "product-images/";

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final String bucket;
    private final String publicBaseUrl;
    private final LocalProductImageStorage localImageStorage;

    public S3ProductImageStorage(
            S3Client s3Client,
            S3Presigner s3Presigner,
            @Value("${app.product-images.s3.bucket}") String bucket,
            @Value("${app.product-images.s3.public-base-url}") String publicBaseUrl,
            LocalProductImageStorage localImageStorage) {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("Product image S3 bucket is required");
        }
        URI publicUri = URI.create(publicBaseUrl == null ? "" : publicBaseUrl.trim());
        if (!"https".equalsIgnoreCase(publicUri.getScheme()) || publicUri.getHost() == null
                || publicUri.getRawQuery() != null || publicUri.getRawFragment() != null) {
            throw new IllegalArgumentException("Product image public base URL must be an HTTPS URL");
        }
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.bucket = bucket.trim();
        this.publicBaseUrl = stripTrailingSlash(publicBaseUrl.trim());
        this.localImageStorage = localImageStorage;
    }

    @Override
    public String save(MultipartFile file) throws IOException {
        ProductImageFile image = ProductImageFile.validate(file);
        String key = IMAGE_PREFIX + UUID.randomUUID() + image.extension();
        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType(image.contentType())
                            .contentLength((long) image.content().length)
                            .cacheControl("private, max-age=3600")
                            .build(),
                    RequestBody.fromBytes(image.content()));
        } catch (SdkException exception) {
            throw new IOException("Could not upload the delivery photo to S3.", exception);
        }
        return publicBaseUrl + "/" + key;
    }

    @Override
    public void delete(String imageUrl) throws IOException {
        String urlPrefix = publicBaseUrl + "/" + IMAGE_PREFIX;
        if (imageUrl == null || !imageUrl.startsWith(urlPrefix)) {
            localImageStorage.delete(imageUrl);
            return;
        }
        String filename = imageUrl.substring(urlPrefix.length());
        if (!filename.matches("[0-9a-fA-F-]{36}\\.(jpg|png|webp)")) {
            return;
        }
        s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(IMAGE_PREFIX + filename)
                .build());
    }

    @Override
    public String getAccessUrl(String imageUrl) {
        if (imageUrl == null) {
            return null;
        }
        URI imageUri;
        URI baseUri;
        try {
            imageUri = URI.create(imageUrl);
            baseUri = URI.create(publicBaseUrl);
        } catch (RuntimeException exception) {
            log.warn("Could not parse product image URL: {}", exception.getMessage());
            return imageUrl;
        }
        String basePath = stripTrailingSlash(baseUri.getPath());
        String pathPrefix = (basePath.isEmpty() ? "" : basePath) + "/" + IMAGE_PREFIX;
        String imagePath = imageUri.getRawPath();
        log.info("S3 image URL validation: baseHost={}, imageHost={}, imagePath={}, pathPrefix={}",
                baseUri.getHost(), imageUri.getHost(), imagePath, pathPrefix);
        if (imageUri.getHost() == null
                || !baseUri.getHost().equalsIgnoreCase(imageUri.getHost())
                || imagePath == null
                || !imagePath.startsWith(pathPrefix)) {
            return imageUrl;
        }
        String key = imagePath.substring(pathPrefix.length());
        if (!key.matches("[0-9a-fA-F-]{36}\\.(jpg|png|webp)")) {
            return imageUrl;
        }
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(IMAGE_PREFIX + key)
                .build();
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofHours(1))
                .getObjectRequest(getObjectRequest)
                .build();
        try {
            return s3Presigner.presignGetObject(presignRequest).url().toString();
        } catch (RuntimeException exception) {
            log.warn("Could not create signed S3 product image URL; returning original URL. Reason: {}: {}",
                    exception.getClass().getSimpleName(), exception.getMessage());
            return imageUrl;
        }
    }

    private static String stripTrailingSlash(String value) {
        return value.replaceAll("/+$", "");
    }
}
