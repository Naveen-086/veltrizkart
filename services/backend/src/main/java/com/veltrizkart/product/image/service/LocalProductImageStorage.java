package com.veltrizkart.product.image.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class LocalProductImageStorage implements ProductImageStorage {

    private final Path storageDirectory;

    public LocalProductImageStorage(
            @Value("${app.product-images.storage-dir:uploads/product-images}") String storageDirectory) {
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    @Override
    public String save(MultipartFile file) throws IOException {
        ProductImageFile image = ProductImageFile.validate(file);
        Files.createDirectories(storageDirectory);
        String filename = UUID.randomUUID() + image.extension();
        Files.write(storageDirectory.resolve(filename), image.content(), StandardOpenOption.CREATE_NEW);
        return "/uploads/products/" + filename;
    }

    @Override
    public void delete(String imageUrl) throws IOException {
        String prefix = "/uploads/products/";
        if (imageUrl == null || !imageUrl.startsWith(prefix)) {
            return;
        }
        String filename = imageUrl.substring(prefix.length());
        if (!filename.matches("[0-9a-fA-F-]{36}\\.(jpg|png|webp)")) {
            return;
        }
        Files.deleteIfExists(storageDirectory.resolve(filename));
    }

    @Override
    public String getAccessUrl(String imageUrl) {
        return imageUrl;
    }

    public Path getStorageDirectory() {
        return storageDirectory;
    }
}
