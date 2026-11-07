package com.veltrizkart.product.image.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.veltrizkart.product.image.service.LocalProductImageStorage;

@Configuration
@ConditionalOnProperty(name = "app.product-images.storage-provider", havingValue = "local", matchIfMissing = true)
public class ProductImageStorageConfiguration implements WebMvcConfigurer {

    private final LocalProductImageStorage imageStorage;

    public ProductImageStorageConfiguration(LocalProductImageStorage imageStorage) {
        this.imageStorage = imageStorage;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/products/**")
                .addResourceLocations(imageStorage.getStorageDirectory().toUri() + "/");
    }
}
