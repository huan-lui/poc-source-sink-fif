
package com.example.source;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class SourceApp {

    static class SourceConfig {
        public String dataSource = "mock";
        public int pageSize = 1000;
        public int maxPages = 3;
    }

    static class SourceStatus {
        public int currentPage = 0;
        public long recordsWritten = 0;
        public String status = "starting";
        public String message = "";
        public long timestamp = System.currentTimeMillis();
    }

    public static void main(String[] args) throws Exception {
        ObjectMapper om = new ObjectMapper();

        // Load configuration
        SourceConfig config = loadConfig(om);

        System.err.println("Source configuration:");
        System.err.println("  dataSource: " + config.dataSource);
        System.err.println("  pageSize: " + config.pageSize);
        System.err.println("  maxPages: " + config.maxPages);
        System.err.println("");

        SourceStatus status = new SourceStatus();

        try {
            status.status = "running";
            updateStatus(om, status);

            try (BufferedWriter out = new BufferedWriter(new OutputStreamWriter(System.out))) {
                int page = 1;
                while (page <= config.maxPages) {
                    status.currentPage = page;
                    status.message = "Fetching page " + page;
                    updateStatus(om, status);

                    List<Map<String, Object>> pageData = fetchPage(page, config);
                    if (pageData.isEmpty()) break;

                    for (Map<String, Object> r : pageData) {
                        out.write(om.writeValueAsString(r));
                        out.newLine();
                        status.recordsWritten++;
                    }
                    out.flush();

                    System.err.println("✓ Page " + page + " complete (" + pageData.size() + " records)");
                    page++;
                }
            }

            status.status = "done";
            status.message = "Completed successfully";
            updateStatus(om, status);

            System.err.println("\n✅ Source completed: " + status.recordsWritten + " records written");

        } catch (Exception e) {
            status.status = "error";
            status.message = e.getMessage();
            updateStatus(om, status);
            System.err.println("\n❌ Source failed: " + e.getMessage());
            throw e;
        }
    }

    private static SourceConfig loadConfig(ObjectMapper om) {
        SourceConfig config = new SourceConfig();

        // Try to load from file first (controller-generated)
        Path configPath = Paths.get("/config/source-config.json");
        if (Files.exists(configPath)) {
            try {
                System.err.println("📖 Loading configuration from " + configPath);
                config = om.readValue(configPath.toFile(), SourceConfig.class);
                return config;
            } catch (Exception e) {
                System.err.println("⚠️  Failed to load config from file: " + e.getMessage());
            }
        }

        // Fallback to environment variable (backward compatibility)
        String configJson = System.getenv("SOURCE_CONFIG");
        if (configJson != null && !configJson.trim().isEmpty()) {
            try {
                System.err.println("📖 Loading configuration from SOURCE_CONFIG env var");
                config = om.readValue(configJson, SourceConfig.class);
                return config;
            } catch (Exception e) {
                System.err.println("⚠️  Failed to parse SOURCE_CONFIG: " + e.getMessage());
            }
        }

        System.err.println("📖 Using default configuration");
        return config;
    }

    private static void updateStatus(ObjectMapper om, SourceStatus status) {
        status.timestamp = System.currentTimeMillis();
        try {
            Path statusDir = Paths.get("/status");
            Files.createDirectories(statusDir);
            Path statusPath = statusDir.resolve("source.status");
            om.writerWithDefaultPrettyPrinter().writeValue(statusPath.toFile(), status);
        } catch (Exception e) {
            // Silently ignore status update failures
        }
    }

    private static List<Map<String, Object>> fetchPage(int page, SourceConfig config) throws InterruptedException {
        List<Map<String, Object>> out = new ArrayList<>();
        for (int i = 0; i < config.pageSize; i++) {
            Map<String, Object> r = new HashMap<>();
            r.put("page", page);
            r.put("id", UUID.randomUUID().toString());
            r.put("ts", System.currentTimeMillis());
            r.put("source", config.dataSource);
            out.add(r);
        }
        Thread.sleep(200);
        return out;
    }
}
