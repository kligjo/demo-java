package com.example.demo;

import java.util.List;

public record BlobWithComments(String fileName, List<BlobComment> comments) {
}
