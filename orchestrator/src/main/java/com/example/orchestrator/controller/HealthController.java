package com.example.orchestrator.controller;

import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;

@Controller("/health")
public class HealthController {

    private final Instant startTime = Instant.now();

    @Get
    public HttpResponse<HealthResponse> health() {
        return HttpResponse.ok(new HealthResponse(
                "UP",
                "Orchestrator is running",
                startTime.toString(),
                Instant.now().toString()
        ));
    }
}

@Serdeable
record HealthResponse(
        String status,
        String message,
        String startTime,
        String currentTime
) {}

