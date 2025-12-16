
package com.example.sink;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.nio.file.*;

public class SinkApp {

    static class SinkConfig {
        public String outputPath = "/output/output.jsonl";
        public int flushInterval = 1000;
    }

    static class SinkStatus {
        public long recordsRead = 0;
        public String status = "starting";
        public String message = "";
        public long timestamp = System.currentTimeMillis();
    }

    public static void main(String[] args) throws Exception {
        ObjectMapper om = new ObjectMapper();

        // Load configuration
        SinkConfig config = loadConfig(om);

        System.err.println("Sink configuration:");
        System.err.println("  outputPath: " + config.outputPath);
        System.err.println("  flushInterval: " + config.flushInterval);
        System.err.println("");

        SinkStatus status = new SinkStatus();

        try {
            status.status = "running";
            status.message = "Starting to read data";
            updateStatus(om, status);

            File outFile = new File(config.outputPath);
            outFile.getParentFile().mkdirs();

            try (
                BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
                BufferedWriter out = new BufferedWriter(new FileWriter(outFile))
            ) {
                String line;
                while ((line = in.readLine()) != null) {
                    out.write(line);
                    out.newLine();
                    status.recordsRead++;

                    if (status.recordsRead % config.flushInterval == 0) {
                        out.flush();
                        status.message = "Flushed at " + status.recordsRead + " records";
                        updateStatus(om, status);
                        System.err.println("💾 Flushed: " + status.recordsRead + " records");
                    }
                }
                out.flush();
            }

            status.status = "done";
            status.message = "Completed successfully";
            updateStatus(om, status);

            System.err.println("\n✅ Sink completed: " + status.recordsRead + " records written to " + config.outputPath);

        } catch (Exception e) {
            status.status = "error";
            status.message = e.getMessage();
            updateStatus(om, status);
            System.err.println("\n❌ Sink failed: " + e.getMessage());
            throw e;
        }
    }

    private static SinkConfig loadConfig(ObjectMapper om) {
        SinkConfig config = new SinkConfig();

        // Try to load from file first (controller-generated)
        Path configPath = Paths.get("/config/sink-config.json");
        if (Files.exists(configPath)) {
            try {
                System.err.println("📖 Loading configuration from " + configPath);
                config = om.readValue(configPath.toFile(), SinkConfig.class);
                return config;
            } catch (Exception e) {
                System.err.println("⚠️  Failed to load config from file: " + e.getMessage());
            }
        }

        // Fallback to environment variable (backward compatibility)
        String configJson = System.getenv("SINK_CONFIG");
        if (configJson != null && !configJson.trim().isEmpty()) {
            try {
                System.err.println("📖 Loading configuration from SINK_CONFIG env var");
                config = om.readValue(configJson, SinkConfig.class);
                return config;
            } catch (Exception e) {
                System.err.println("⚠️  Failed to parse SINK_CONFIG: " + e.getMessage());
            }
        }

        System.err.println("📖 Using default configuration");
        return config;
    }

    private static void updateStatus(ObjectMapper om, SinkStatus status) {
        status.timestamp = System.currentTimeMillis();
        try {
            Path statusDir = Paths.get("/status");
            Files.createDirectories(statusDir);
            Path statusPath = statusDir.resolve("sink.status");
            om.writerWithDefaultPrettyPrinter().writeValue(statusPath.toFile(), status);
        } catch (Exception e) {
            // Silently ignore status update failures
        }
    }
}
