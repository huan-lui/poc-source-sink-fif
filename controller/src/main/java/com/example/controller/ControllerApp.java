package com.example.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class ControllerApp {

    private static final ObjectMapper om = new ObjectMapper();

    // Mock database: configId -> configuration
    private static final Map<String, Configuration> CONFIG_DATABASE = new HashMap<>();

    static {
        // Populate mock database with sample configurations
        CONFIG_DATABASE.put("small-test", new Configuration(
            new SourceConfig("test-small", 100, 1),
            new SinkConfig("/output/small-test.jsonl", 50)
        ));

        CONFIG_DATABASE.put("medium-batch", new Configuration(
            new SourceConfig("batch-medium", 500, 5),
            new SinkConfig("/output/medium-batch.jsonl", 250)
        ));

        CONFIG_DATABASE.put("large-production", new Configuration(
            new SourceConfig("production-api", 1000, 100),
            new SinkConfig("/output/production-data.jsonl", 1000)
        ));

        CONFIG_DATABASE.put("default", new Configuration(
            new SourceConfig("mock", 1000, 3),
            new SinkConfig("/output/output.jsonl", 1000)
        ));
    }

    public static void main(String[] args) throws Exception {
        String mode = System.getenv().getOrDefault("MODE", "init");

        System.err.println("=================================================");
        System.err.println("Controller starting in mode: " + mode);
        System.err.println("=================================================");

        switch (mode) {
            case "init" -> runInitMode();
            case "monitor" -> runMonitorMode();
            default -> {
                System.err.println("Unknown mode: " + mode);
                System.exit(1);
            }
        }
    }

    private static void runInitMode() throws Exception {
        System.err.println("\n🔧 INIT MODE: Loading configuration from database");

        String configId = System.getenv().getOrDefault("CONFIG_ID", "default");
        System.err.println("Config ID: " + configId);

        // Simulate database lookup
        System.err.println("📊 Querying configuration database...");
        Thread.sleep(500); // Simulate DB latency

        Configuration config = CONFIG_DATABASE.get(configId);
        if (config == null) {
            System.err.println("⚠️  Config not found for ID: " + configId + ", using default");
            config = CONFIG_DATABASE.get("default");
        }

        System.err.println("✅ Configuration loaded:");
        System.err.println("   Source: " + om.writeValueAsString(config.source));
        System.err.println("   Sink: " + om.writeValueAsString(config.sink));

        // Write configurations to files
        Path configDir = Paths.get("/config");
        Files.createDirectories(configDir);

        Path sourceConfigPath = configDir.resolve("source-config.json");
        Path sinkConfigPath = configDir.resolve("sink-config.json");

        om.writerWithDefaultPrettyPrinter().writeValue(sourceConfigPath.toFile(), config.source);
        om.writerWithDefaultPrettyPrinter().writeValue(sinkConfigPath.toFile(), config.sink);

        System.err.println("\n📝 Configuration files written:");
        System.err.println("   " + sourceConfigPath);
        System.err.println("   " + sinkConfigPath);

        System.err.println("\n✅ Init complete. Source and Sink containers can now start.");
    }

    private static void runMonitorMode() throws Exception {
        System.err.println("\n👁️  MONITOR MODE: Watching for status updates");

        Path statusDir = Paths.get("/status");
        Files.createDirectories(statusDir);

        Path sourceStatusPath = statusDir.resolve("source.status");
        Path sinkStatusPath = statusDir.resolve("sink.status");

        System.err.println("Monitoring:");
        System.err.println("   " + sourceStatusPath);
        System.err.println("   " + sinkStatusPath);
        System.err.println("");

        Map<String, String> lastSourceStatus = new HashMap<>();
        Map<String, String> lastSinkStatus = new HashMap<>();

        int checkCount = 0;

        while (true) {
            checkCount++;
            boolean sourceComplete = false;
            boolean sinkComplete = false;

            // Read source status
            if (Files.exists(sourceStatusPath)) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> sourceStatus = om.readValue(sourceStatusPath.toFile(), Map.class);
                    String status = (String) sourceStatus.get("status");

                    if (!sourceStatus.toString().equals(lastSourceStatus.toString())) {
                        System.err.println("[" + new Date() + "] SOURCE: " + sourceStatus);
                        lastSourceStatus.clear();
                        lastSourceStatus.put("data", sourceStatus.toString());
                    }

                    if ("done".equals(status) || "error".equals(status)) {
                        sourceComplete = true;
                    }
                } catch (Exception e) {
                    // Ignore parse errors (file might be being written)
                }
            }

            // Read sink status
            if (Files.exists(sinkStatusPath)) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> sinkStatus = om.readValue(sinkStatusPath.toFile(), Map.class);
                    String status = (String) sinkStatus.get("status");

                    if (!sinkStatus.toString().equals(lastSinkStatus.toString())) {
                        System.err.println("[" + new Date() + "] SINK: " + sinkStatus);
                        lastSinkStatus.clear();
                        lastSinkStatus.put("data", sinkStatus.toString());
                    }

                    if ("done".equals(status) || "error".equals(status)) {
                        sinkComplete = true;
                    }
                } catch (Exception e) {
                    // Ignore parse errors
                }
            }

            // Exit if both are complete
            if (sourceComplete && sinkComplete) {
                System.err.println("\n✅ Both source and sink have completed. Monitor exiting.");
                break;
            }

            // Log every 10 checks that we're still alive
            if (checkCount % 10 == 0) {
                System.err.println("[" + new Date() + "] Still monitoring... (check #" + checkCount + ")");
            }

            Thread.sleep(2000); // Check every 2 seconds
        }

        System.err.println("👋 Monitor shutting down gracefully.");
    }
}

// Configuration classes
class Configuration {
    public SourceConfig source;
    public SinkConfig sink;

    public Configuration() {}

    public Configuration(SourceConfig source, SinkConfig sink) {
        this.source = source;
        this.sink = sink;
    }
}

class SourceConfig {
    public String dataSource;
    public int pageSize;
    public int maxPages;

    public SourceConfig() {}

    public SourceConfig(String dataSource, int pageSize, int maxPages) {
        this.dataSource = dataSource;
        this.pageSize = pageSize;
        this.maxPages = maxPages;
    }
}

class SinkConfig {
    public String outputPath;
    public int flushInterval;

    public SinkConfig() {}

    public SinkConfig(String outputPath, int flushInterval) {
        this.outputPath = outputPath;
        this.flushInterval = flushInterval;
    }
}

