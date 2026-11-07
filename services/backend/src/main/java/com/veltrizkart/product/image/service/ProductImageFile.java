package com.veltrizkart.product.image.service;

import java.io.IOException;

import org.springframework.web.multipart.MultipartFile;

record ProductImageFile(byte[] content, String extension, String contentType) {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;

    static ProductImageFile validate(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Select an image to upload");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Images must be 5 MB or smaller");
        }

        byte[] content = file.getBytes();
        String contentType = file.getContentType();
        String extension = getVerifiedExtension(contentType, content);
        return new ProductImageFile(content, extension, contentType);
    }

    private static String getVerifiedExtension(String contentType, byte[] content) {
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
