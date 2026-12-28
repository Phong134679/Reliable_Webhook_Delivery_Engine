package com.example.webhookengine;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

@SpringBootApplication
public class WebhookEngineApplication {

    public static void main(String[] args) {
        ensureDataDirectory();
        SpringApplication.run(WebhookEngineApplication.class, args);
    }

    private static void ensureDataDirectory() {
        try {
            Files.createDirectories(Path.of("data"));
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to create SQLite data directory", ex);
        }
    }
}
