package com.example.demo;

import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusProcessorClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.logging.Logger;

@Component
@ConditionalOnProperty(name = "AZURE_SERVICEBUS_CONNECTION_STRING")
public class BlobNotificationListener {

    private static final Logger logger = Logger.getLogger(BlobNotificationListener.class.getName());

    @Value("${AZURE_SERVICEBUS_CONNECTION_STRING}")
    private String connectionString;

    private ServiceBusProcessorClient processorClient;

    @PostConstruct
    public void init() {
        try {
            logger.info("Initializing Service Bus listener...");

            processorClient = new ServiceBusClientBuilder()
                    .connectionString(connectionString)
                    .processor()
                    .queueName("blob-notifications")
                    .processMessage(context -> {
                        String message = context.getMessage().getBody().toString();
                        logger.info("==============================================");
                        logger.info("Received blob notification from Service Bus:");
                        logger.info(message);
                        logger.info("==============================================");
                    })
                    .processError(context -> {
                        logger.severe("Error processing message: " + context.getException().getMessage());
                    })
                    .buildProcessorClient();

            processorClient.start();
            logger.info("Service Bus listener started successfully");
        } catch (Exception e) {
            logger.severe("Failed to start Service Bus listener: " + e.getMessage());
            // Don't throw exception - allow app to start even if Service Bus fails
        }
    }

    @PreDestroy
    public void cleanup() {
        if (processorClient != null) {
            processorClient.close();
            logger.info("Service Bus listener stopped");
        }
    }
}
