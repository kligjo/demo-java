package com.example.demo;

import java.io.InputStream;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobHttpHeaders;

@Service
@ConditionalOnProperty(name = "AZURE_STORAGE_CONNECTION_STRING")
public class AzureBlobStorageService {

    private final BlobServiceClient blobServiceClient;
    private final String defaultContainer;

    public AzureBlobStorageService(@Value("${AZURE_STORAGE_CONNECTION_STRING}") String connectionString,
            @Value("${azure.storage.container}") String defaultContainer) {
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

    public List<String> listBlobs() {
        BlobContainerClient container = blobServiceClient.getBlobContainerClient(defaultContainer);
        if (!container.exists()) {
            return List.of();
        }
        return container.listBlobs().stream()
                .map(blob -> blob.getName())
                .toList();
    }
}
