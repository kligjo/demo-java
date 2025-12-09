package com.example.demo;

import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;

public interface DocumentProcessor {
    DocumentResponse process(MultipartFile file) throws IOException;
}
