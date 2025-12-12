package com.example.demo;

import java.time.Instant;

public record BlobNotification(String fileName, long fileSize, Instant timestamp) {
}
