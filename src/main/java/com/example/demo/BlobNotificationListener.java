package com.example.demo;

import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusProcessorClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.logging.Logger;

@Component
public class BlobNotificationListener {

    private static final Logger logger = Logger.getLogger(BlobNotificationListener.class.getName());

    @Value("${AZURE_SERVICEBUS_CONNECTION_STRING:}")
    private String connectionString;

    private ServiceBusProcessorClient processorClient;

    @PostConstruct
    public void init() {
        if (connectionString == null || connectionString.isEmpty()) {
            logger.warning("Service Bus connection string not configured. Listener will not start.");
            return;
        }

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
    }

    @PreDestroy
    public void cleanup() {
        if (processorClient != null) {
            processorClient.close();
            logger.info("Service Bus listener stopped");
        }
    }
}
