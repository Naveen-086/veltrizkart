package com.veltrizkart.product.image.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

class S3ProductImageStorageTest {

    @TempDir
    Path tempDirectory;

    private final S3Client s3Client = org.mockito.Mockito.mock(S3Client.class);
    private final S3Presigner s3Presigner = S3Presigner.builder()
            .region(software.amazon.awssdk.regions.Region.AP_SOUTH_1)
            .credentialsProvider(software.amazon.awssdk.auth.credentials.StaticCredentialsProvider.create(
                    software.amazon.awssdk.auth.credentials.AwsBasicCredentials.create("test-key", "test-secret")))
            .build();

    private S3ProductImageStorage storage() {
        return new S3ProductImageStorage(
                s3Client,
                s3Presigner,
                "product-images",
                "https://images.example.com/",
                new LocalProductImageStorage(tempDirectory.toString()));
    }

    @Test
    void uploadsSellerImageUnderProductPrefixAndReturnsStoredObjectUrl() throws Exception {
        byte[] pngContent = {(byte) 0x89, 'P', 'N', 'G', 0x0d, 0x0a, 0x1a, 0x0a};
        MockMultipartFile file = new MockMultipartFile("file", "product.png", "image/png", pngContent);

        String imageUrl = storage().save(file);

        assertTrue(imageUrl.matches(
                "https://images\\.example\\.com/product-images/[0-9a-fA-F-]{36}\\.png"));
        verify(s3Client).putObject(
                argThat((PutObjectRequest request) -> request.bucket().equals("product-images")
                        && request.key().startsWith("product-images/")
                        && request.contentType().equals("image/png")
                        && request.contentLength() == pngContent.length),
                any(RequestBody.class));
    }

    @Test
    void deletesOnlyObjectsManagedByThisStorage() throws Exception {
        String imageUrl = "https://images.example.com/product-images/01234567-89ab-cdef-0123-456789abcdef.webp";

        storage().delete(imageUrl);
        storage().delete("https://elsewhere.example.com/product-images/01234567-89ab-cdef-0123-456789abcdef.webp");

        verify(s3Client).deleteObject(argThat((DeleteObjectRequest request) ->
                request.bucket().equals("product-images")
                        && request.key().equals("product-images/01234567-89ab-cdef-0123-456789abcdef.webp")));
    }

    @Test
    void rejectsNonHttpsPublicImageUrl() {
        assertThrows(IllegalArgumentException.class,
                () -> new S3ProductImageStorage(
                        s3Client,
                        s3Presigner,
                        "product-images",
                        "http://images.example.com",
                        new LocalProductImageStorage(tempDirectory.toString())));
        verifyNoInteractions(s3Client);
    }

    @Test
    void signsApprovedImageReadsForPrivateBucket() {
        String imageUrl = "https://images.example.com/product-images/01234567-89ab-cdef-0123-456789abcdef.webp";

        String signedUrl = storage().getAccessUrl(imageUrl);

        assertTrue(signedUrl.startsWith("https://product-images.s3.ap-south-1.amazonaws.com/product-images/"));
        assertTrue(signedUrl.contains("X-Amz-Signature="));
        assertTrue(signedUrl.contains("X-Amz-Expires=3600"));
    }

    @Test
    void doesNotSignExternalUrls() {
        String externalUrl = "https://cdn.example.com/product.jpg";

        assertEquals(externalUrl, storage().getAccessUrl(externalUrl));
    }

    @Test
    void deletesLegacyLocalImageWithoutCallingS3() throws IOException {
        LocalProductImageStorage localStorage = new LocalProductImageStorage(tempDirectory.toString());
        byte[] pngContent = {(byte) 0x89, 'P', 'N', 'G', 0x0d, 0x0a, 0x1a, 0x0a};
        String imageUrl = localStorage.save(
                new MockMultipartFile("file", "product.png", "image/png", pngContent));
        Path legacyImage = tempDirectory.resolve(imageUrl.substring(imageUrl.lastIndexOf('/') + 1));

        new S3ProductImageStorage(
                s3Client,
                s3Presigner,
                "product-images",
                "https://images.example.com",
                localStorage).delete(imageUrl);

        assertFalse(Files.exists(legacyImage));
        verifyNoInteractions(s3Client);
    }
}
