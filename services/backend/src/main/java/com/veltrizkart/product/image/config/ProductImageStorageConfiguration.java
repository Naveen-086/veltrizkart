package com.veltrizkart.product.image.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.veltrizkart.product.image.service.ProductImageStorage;

@Configuration
public class ProductImageStorageConfiguration implements WebMvcConfigurer {

    private final ProductImageStorage imageStorage;

    public ProductImageStorageConfiguration(ProductImageStorage imageStorage) {
        this.imageStorage = imageStorage;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/products/**")
                .addResourceLocations(imageStorage.getStorageDirectory().toUri() + "/");
    }
}
