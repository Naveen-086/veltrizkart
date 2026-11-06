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
public class ProductImageStorage {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private final Path storageDirectory;

    public ProductImageStorage(
            @Value("${app.product-images.storage-dir:uploads/product-images}") String storageDirectory) {
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    public String save(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Select an image to upload");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Images must be 5 MB or smaller");
        }

        byte[] content = file.getBytes();
        String extension = getVerifiedExtension(file.getContentType(), content);
        Files.createDirectories(storageDirectory);
        String filename = UUID.randomUUID() + extension;
        Files.write(storageDirectory.resolve(filename), content, StandardOpenOption.CREATE_NEW);
        return "/uploads/products/" + filename;
    }

    public void delete(String imageUrl) throws IOException {
        String filename = imageUrl.substring(imageUrl.lastIndexOf('/') + 1);
        Files.deleteIfExists(storageDirectory.resolve(filename).normalize());
    }

    public Path getStorageDirectory() {
        return storageDirectory;
    }

    private String getVerifiedExtension(String contentType, byte[] content) {
        if ("image/jpeg".equals(contentType)
                && content.length >= 3
                && (content[0] & 0xff) == 0xff
                && (content[1] & 0xff) == 0xd8
                && (content[2] & 0xff) == 0xff) {
            return ".jpg";
        }
        if ("image/png".equals(contentType)
                && content.length >= 8
                && (content[0] & 0xff) == 0x89
                && content[1] == 'P'
                && content[2] == 'N'
                && content[3] == 'G'
                && content[4] == 0x0d
                && content[5] == 0x0a
                && content[6] == 0x1a
                && content[7] == 0x0a) {
            return ".png";
        }
        if ("image/webp".equals(contentType)
                && content.length >= 12
                && content[0] == 'R'
                && content[1] == 'I'
                && content[2] == 'F'
                && content[3] == 'F'
                && content[8] == 'W'
                && content[9] == 'E'
                && content[10] == 'B'
                && content[11] == 'P') {
            return ".webp";
        }
        throw new IllegalArgumentException("Upload a valid JPEG, PNG, or WebP image");
    }

}
