package com.veltrizkart.product.image.service;

import java.io.IOException;

import org.springframework.web.multipart.MultipartFile;

public interface ProductImageStorage {

    String save(MultipartFile file) throws IOException;

    void delete(String imageUrl) throws IOException;

    String getAccessUrl(String imageUrl);
}
