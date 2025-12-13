package com.example.demo;

import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusReceiverClient;
import com.azure.messaging.servicebus.ServiceBusReceivedMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@ConditionalOnProperty(name = "AZURE_SERVICEBUS_CONNECTION_STRING")
public class BlobNotificationController {

    private static final Logger logger = LoggerFactory.getLogger(BlobNotificationController.class);

    @Value("${AZURE_SERVICEBUS_CONNECTION_STRING:}")
    private String connectionString;

    @GetMapping("/check")
    public List<String> checkNotifications(
            @RequestParam(defaultValue = "10") int maxMessages,
            @RequestParam(defaultValue = "5") int timeoutSeconds) {

        logger.info("Checking for Service Bus notifications (max: {}, timeout: {}s)", maxMessages, timeoutSeconds);

        List<String> messages = new ArrayList<>();

        try (ServiceBusReceiverClient receiver = new ServiceBusClientBuilder()
                .connectionString(connectionString)
                .receiver()
                .queueName("blob-notifications")
                .buildClient()) {

            Iterable<ServiceBusReceivedMessage> receivedMessages = receiver.receiveMessages(
                    maxMessages,
                    Duration.ofSeconds(timeoutSeconds));

            for (ServiceBusReceivedMessage message : receivedMessages) {
                String body = message.getBody().toString();
                logger.info("==============================================");
                logger.info("BLOB NOTIFICATION RECEIVED FROM SERVICE BUS");
                logger.info("Message: {}", body);
                logger.info("==============================================");

                messages.add(body);
                receiver.complete(message);
            }

            logger.info("Retrieved {} messages from Service Bus", messages.size());

        } catch (Exception e) {
            logger.error("Failed to check Service Bus notifications: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to check notifications", e);
        }

        return messages;
    }
}
