package com.veltrizkart.product.image.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class ProductImageStorageTest {

    @TempDir
    Path tempDirectory;

    @Test
    void savesPngImageUsingGeneratedFilename() throws IOException {
        byte[] pngHeader = {(byte) 0x89, 'P', 'N', 'G', 0x0d, 0x0a, 0x1a, 0x0a, 1, 2};
        ProductImageStorage storage = new LocalProductImageStorage(tempDirectory.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "product.png", "image/png", pngHeader);

        String imageUrl = storage.save(file);
        Path savedImage = tempDirectory.resolve(imageUrl.substring(imageUrl.lastIndexOf('/') + 1));

        assertArrayEquals(pngHeader, Files.readAllBytes(savedImage));
        assertEquals(imageUrl, storage.getAccessUrl(imageUrl));
        storage.delete(imageUrl);
        assertFalse(Files.exists(savedImage));
    }

    @Test
    void rejectsUnsupportedOrMismatchedImageContent() {
        ProductImageStorage storage = new LocalProductImageStorage(tempDirectory.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "product.png", "image/png", "not an image".getBytes());

        assertThrows(IllegalArgumentException.class, () -> storage.save(file));
    }

    @Test
    void rejectsImagesLargerThanFiveMegabytes() {
        ProductImageStorage storage = new LocalProductImageStorage(tempDirectory.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "product.png", "image/png", new byte[5 * 1024 * 1024 + 1]);

        assertThrows(IllegalArgumentException.class, () -> storage.save(file));
    }
}
