package com.example.demo;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class SimpleDocumentProcessor implements DocumentProcessor {

    private final AzureBlobStorageService storageService;

    public SimpleDocumentProcessor(AzureBlobStorageService storageService) {
        this.storageService = storageService;
    }

    @Override
    public DocumentResponse process(MultipartFile file) throws IOException {
        long size = file.getSize();
        long processed = 0;
        String url = null;
        try (InputStream in = file.getInputStream()) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) != -1) {
                processed += r;
            }
        }
        // Re-open stream to upload (multipart may support getInputStream again)
        try (InputStream in2 = file.getInputStream()) {
            url = storageService.upload(file.getOriginalFilename(), in2, size, file.getContentType());
        }

        String message = url != null ? "uploaded:" + url : "processed";
        return new DocumentResponse(file.getOriginalFilename(), size, processed, message);
    }
}
