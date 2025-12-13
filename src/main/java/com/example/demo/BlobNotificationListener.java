package com.example.demo;

import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusProcessorClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
            logger.warning("AZURE_SERVICEBUS_CONNECTION_STRING not configured. Service Bus listener will not start.");
            return;
        }

        try {
            logger.info("Initializing Service Bus listener...");

            processorClient = new ServiceBusClientBuilder()
                    .connectionString(connectionString)
                    .processor()
                    .queueName("blob-notifications")
                    .processMessage(context -> {
                        String message = context.getMessage().getBody().toString();
                        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
                        String logMessage = String.format("[%s] Received blob notification: %s%n", timestamp, message);

                        // Log to console
                        logger.info("==============================================");
                        logger.info("Received blob notification from Service Bus:");
                        logger.info(message);
                        logger.info("==============================================");

                        // Log to file
                        writeToLogFile(logMessage);
                    })
                    .processError(context -> {
                        logger.severe("Error processing message: " + context.getException().getMessage());
                    })
                    .buildProcessorClient();

            processorClient.start();
            logger.info("Service Bus listener started successfully");
        } catch (Exception e) {
            logger.severe("Failed to start Service Bus listener: " + e.getMessage());
            e.printStackTrace();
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

    private void writeToLogFile(String message) {
        try (FileWriter fw = new FileWriter("/home/log.txt", true);
                PrintWriter pw = new PrintWriter(fw)) {
            pw.print(message);
        } catch (IOException e) {
            logger.severe("Failed to write to log file: " + e.getMessage());
        }
    }
}
