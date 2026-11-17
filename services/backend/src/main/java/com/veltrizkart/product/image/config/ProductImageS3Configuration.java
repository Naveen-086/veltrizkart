package com.veltrizkart.product.image.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
@ConditionalOnProperty(name = "app.product-images.storage-provider", havingValue = "s3")
public class ProductImageS3Configuration {

    /**
     * Builds a credentials provider.
     * When both access-key and secret-key are set in properties/env-vars, explicit
     * static credentials are used (good for local dev and CI).
     * Otherwise the default AWS credential chain is used (instance profile, ECS
     * task role, environment variables AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY, etc.).
     */
    private AwsCredentialsProvider credentialsProvider(String accessKey, String secretKey) {
        if (accessKey != null && !accessKey.isBlank()
                && secretKey != null && !secretKey.isBlank()) {
            return StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(accessKey.trim(), secretKey.trim()));
        }
        return DefaultCredentialsProvider.create();
    }

    @Bean
    S3Client productImageS3Client(
            @Value("${app.product-images.s3.region}") String region,
            @Value("${app.product-images.s3.access-key:}") String accessKey,
            @Value("${app.product-images.s3.secret-key:}") String secretKey) {
        return S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(credentialsProvider(accessKey, secretKey))
                .build();
    }

    @Bean
    S3Presigner productImageS3Presigner(
            @Value("${app.product-images.s3.region}") String region,
            @Value("${app.product-images.s3.access-key:}") String accessKey,
            @Value("${app.product-images.s3.secret-key:}") String secretKey) {
        return S3Presigner.builder()
                .region(Region.of(region))
                .credentialsProvider(credentialsProvider(accessKey, secretKey))
                .build();
    }
}
