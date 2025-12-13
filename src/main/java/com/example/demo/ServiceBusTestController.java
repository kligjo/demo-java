package com.example.demo;

import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import com.azure.messaging.servicebus.ServiceBusMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/test")
@ConditionalOnProperty(name = "AZURE_SERVICEBUS_CONNECTION_STRING")
public class ServiceBusTestController {

    @Value("${AZURE_SERVICEBUS_CONNECTION_STRING:}")
    private String connectionString;

    @PostMapping("/send-notification")
    public String sendTestNotification(@RequestBody TestNotificationRequest request) {
        try {
            ServiceBusSenderClient senderClient = new ServiceBusClientBuilder()
                    .connectionString(connectionString)
                    .sender()
                    .queueName("blob-notifications")
                    .buildClient();

            String jsonMessage = String.format(
                    "{\"fileName\":\"%s\",\"fileSize\":%d,\"timestamp\":\"%s\"}",
                    request.getFileName(),
                    request.getFileSize(),
                    Instant.now().toString());

            ServiceBusMessage message = new ServiceBusMessage(jsonMessage);
            senderClient.sendMessage(message);
            senderClient.close();

            return "Message sent successfully: " + jsonMessage;
        } catch (Exception e) {
            return "Failed to send message: " + e.getMessage();
        }
    }
}

class TestNotificationRequest {
    private String fileName;
    private int fileSize;

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public int getFileSize() {
        return fileSize;
    }

    public void setFileSize(int fileSize) {
        this.fileSize = fileSize;
    }
}
