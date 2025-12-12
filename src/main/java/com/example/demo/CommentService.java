package com.example.demo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class CommentService {

    private final Path commentsFile;

    public CommentService() {
        this.commentsFile = Paths.get("blob-comments.txt").toAbsolutePath();
        initializeFile();
    }

    private void initializeFile() {
        try {
            if (!Files.exists(commentsFile)) {
                Files.createFile(commentsFile);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize comments file", e);
        }
    }

    public void addComment(String fileName, String comment) {
        Instant now = Instant.now();
        String line = String.format("%s|%s|%s%n", fileName, comment, now);

        try {
            Files.writeString(commentsFile, line, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write comment to file", e);
        }
    }

    public List<BlobComment> getComments(String fileName) {
        try {
            List<String> lines = Files.readAllLines(commentsFile);
            List<BlobComment> comments = new ArrayList<>();

            for (String line : lines) {
                if (line.trim().isEmpty())
                    continue;
                String[] parts = line.split("\\|");
                if (parts.length >= 3 && parts[0].equals(fileName)) {
                    comments.add(new BlobComment(
                            parts[0],
                            parts[1],
                            Instant.parse(parts[2])));
                }
            }

            return comments;
        } catch (IOException e) {
            throw new RuntimeException("Failed to read comments from file", e);
        }
    }

    public List<BlobComment> getAllComments() {
        try {
            List<String> lines = Files.readAllLines(commentsFile);
            List<BlobComment> comments = new ArrayList<>();

            for (String line : lines) {
                if (line.trim().isEmpty())
                    continue;
                String[] parts = line.split("\\|");
                if (parts.length >= 3) {
                    comments.add(new BlobComment(
                            parts[0],
                            parts[1],
                            Instant.parse(parts[2])));
                }
            }

            return comments;
        } catch (IOException e) {
            throw new RuntimeException("Failed to read comments from file", e);
        }
    }
}
