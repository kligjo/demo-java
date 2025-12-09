package com.example.demo;

public record DocumentResponse(String fileName, long size, long processedBytes, String message) {
}
