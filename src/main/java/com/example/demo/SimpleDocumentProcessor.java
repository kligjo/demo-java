package com.example.demo;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class SimpleDocumentProcessor implements DocumentProcessor {

    @Override
    public DocumentResponse process(MultipartFile file) throws IOException {
        long size = file.getSize();
        long processed = 0;
        try (InputStream in = file.getInputStream()) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) != -1) {
                processed += r;
            }
        }
        return new DocumentResponse(file.getOriginalFilename(), size, processed, "processed");
    }
}
