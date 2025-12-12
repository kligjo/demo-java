package com.example.demo;

import java.time.Instant;

public record BlobComment(String fileName, String comment, Instant createdAt) {
}
