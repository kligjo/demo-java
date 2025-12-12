package com.example.functions;

import com.microsoft.azure.functions.annotation.*;
import com.microsoft.azure.functions.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Azure Function that triggers when a blob is uploaded to the "files"
 * container.
 * Sends a notification to the Spring Boot app's API endpoint.
 */
public class BlobTriggerFunction {

    @FunctionName("BlobTriggerNotification")
    public void run(
            @BlobTrigger(name = "blob", path = "files/{name}", connection = "AzureWebJobsStorage") byte[] content,
            @BindingName("name") String name,
            final ExecutionContext context) {
        context.getLogger().info("Blob trigger function processed blob: " + name +
                " Size: " + content.length + " Bytes");

        // Get API endpoint from environment variable
        String apiEndpoint = System.getenv("API_ENDPOINT");
        if (apiEndpoint == null || apiEndpoint.isEmpty()) {
            context.getLogger().warning("API_ENDPOINT environment variable is not set");
            return;
        }

        // Send notification to Spring Boot app
        try {
            sendNotification(apiEndpoint, name, content.length, context);
            context.getLogger().info("Successfully sent notification for blob: " + name);
        } catch (Exception e) {
            context.getLogger().severe("Failed to send notification: " + e.getMessage());
        }
    }

    private void sendNotification(String apiEndpoint, String fileName, int fileSize, ExecutionContext context)
            throws Exception {
        URL url = new URL(apiEndpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        try {
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            // Create JSON payload
            String jsonPayload = String.format(
                    "{\"fileName\":\"%s\",\"fileSize\":%d,\"timestamp\":\"%s\"}",
                    fileName,
                    fileSize,
                    java.time.Instant.now().toString());

            // Send request
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonPayload.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // Read response
            int responseCode = conn.getResponseCode();
            context.getLogger().info("API Response Code: " + responseCode);

            if (responseCode == HttpURLConnection.HTTP_OK) {
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    StringBuilder response = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }
                    context.getLogger().info("API Response: " + response.toString());
                }
            } else {
                context.getLogger().warning("API returned non-OK status: " + responseCode);
            }
        } finally {
            conn.disconnect();
        }
    }
}
