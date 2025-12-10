package com.example.demo;

import java.io.InputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobHttpHeaders;

@Service
public class AzureBlobStorageService {

    private final BlobServiceClient blobServiceClient;
    private final String defaultContainer;

    public AzureBlobStorageService(@Value("${AZURE_STORAGE_CONNECTION_STRING:}") String connectionString,
            @Value("${azure.storage.container:documents}") String defaultContainer) {
        if (connectionString == null || connectionString.isBlank()) {
            throw new IllegalStateException("AZURE_STORAGE_CONNECTION_STRING is not configured");
        }
        this.blobServiceClient = new BlobServiceClientBuilder().connectionString(connectionString).buildClient();
        this.defaultContainer = defaultContainer;
    }

    public String upload(String blobName, InputStream data, long length, String contentType) {
        BlobContainerClient container = blobServiceClient.getBlobContainerClient(defaultContainer);
        if (!container.exists()) {
            container.create();
        }
        BlobClient blobClient = container.getBlobClient(blobName);
        BlobHttpHeaders headers = new BlobHttpHeaders();
        if (contentType != null) {
            headers.setContentType(contentType);
        }
        // upload (overwrites if exists)
        blobClient.upload(BinaryData.fromStream(data, length), true);
        blobClient.setHttpHeaders(headers);
        return blobClient.getBlobUrl();
    }
}
