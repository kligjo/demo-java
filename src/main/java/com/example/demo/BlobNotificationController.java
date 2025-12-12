package com.example.demo;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/blob-notifications")
public class BlobNotificationController {

    @PostMapping
    public ResponseEntity<String> receiveNotification(@RequestBody BlobNotification notification) {
        System.out.println("==============================================");
        System.out.println("📦 BLOB UPLOADED NOTIFICATION");
        System.out.println("File: " + notification.fileName());
        System.out.println("Size: " + notification.fileSize() + " bytes");
        System.out.println("Time: " + notification.timestamp());
        System.out.println("==============================================");

        return ResponseEntity.ok("Notification received for: " + notification.fileName());
    }
}
