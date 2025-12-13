package com.example.demo;

import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

import java.util.logging.Logger;

@Component
public class BlobNotificationListener {

    private static final Logger logger = Logger.getLogger(BlobNotificationListener.class.getName());

    @JmsListener(destination = "blob-notifications", containerFactory = "jmsListenerContainerFactory")
    public void receiveMessage(String message) {
        logger.info("==============================================");
        logger.info("Received blob notification from Service Bus:");
        logger.info(message);
        logger.info("==============================================");
        
        // You can parse the JSON message here if needed
        // Example: ObjectMapper mapper = new ObjectMapper();
        // BlobNotification notification = mapper.readValue(message, BlobNotification.class);
    }
}
