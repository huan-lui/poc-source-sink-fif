package com.example.orchestrator.controller;

import com.example.orchestrator.service.KubernetesJobService;
import io.fabric8.kubernetes.api.model.batch.v1.Job;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.*;
import io.micronaut.serde.annotation.Serdeable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Controller("/api/jobs")
public class JobController {

    private static final Logger LOG = LoggerFactory.getLogger(JobController.class);

    private final KubernetesJobService jobService;

    public JobController(KubernetesJobService jobService) {
        this.jobService = jobService;
    }

    @Post("/create")
    public HttpResponse<JobResponse> createJob(@Body JobRequest request) {
        String configId = request.configId() != null ? request.configId() : "default";
        boolean enableMonitoring = request.enableMonitoring() != null ? request.enableMonitoring() : false;

        LOG.info("Received request to create job with configId: {}, monitoring: {}",
                configId, enableMonitoring);

        try {
            Job job = jobService.createFifoJob(
                    request.namespace() != null ? request.namespace() : "default",
                    request.sourceImage(),
                    request.sinkImage(),
                    request.ttlSecondsAfterFinished(),
                    configId,
                    enableMonitoring
            );

            return HttpResponse.ok(new JobResponse(
                    job.getMetadata().getName(),
                    job.getMetadata().getNamespace(),
                    "Job created successfully with configId: " + configId +
                    ". Will be auto-deleted " +
                    (request.ttlSecondsAfterFinished() != null ? request.ttlSecondsAfterFinished() : 300) +
                    "s after completion.",
                    true
            ));
        } catch (Exception e) {
            LOG.error("Error creating job", e);
            return HttpResponse.serverError(new JobResponse(
                    null,
                    null,
                    "Error creating job: " + e.getMessage(),
                    false
            ));
        }
    }

    @Get("/status/{namespace}/{jobName}")
    public HttpResponse<JobStatusResponse> getJobStatus(
            @PathVariable String namespace,
            @PathVariable String jobName) {

        LOG.info("Getting status for job: {} in namespace: {}", jobName, namespace);

        try {
            Job job = jobService.getJobStatus(namespace, jobName);

            if (job == null) {
                return HttpResponse.notFound();
            }

            Integer active = job.getStatus().getActive();
            Integer succeeded = job.getStatus().getSucceeded();
            Integer failed = job.getStatus().getFailed();

            return HttpResponse.ok(new JobStatusResponse(
                    jobName,
                    namespace,
                    active != null ? active : 0,
                    succeeded != null ? succeeded : 0,
                    failed != null ? failed : 0
            ));
        } catch (Exception e) {
            LOG.error("Error getting job status", e);
            return HttpResponse.serverError();
        }
    }

    @Delete("/{namespace}/{jobName}")
    public HttpResponse<String> deleteJob(
            @PathVariable String namespace,
            @PathVariable String jobName) {

        LOG.info("Deleting job: {} in namespace: {}", jobName, namespace);

        try {
            boolean deleted = jobService.deleteJob(namespace, jobName);

            if (deleted) {
                return HttpResponse.ok("Job deleted successfully");
            } else {
                return HttpResponse.notFound("Job not found");
            }
        } catch (Exception e) {
            LOG.error("Error deleting job", e);
            return HttpResponse.serverError("Error deleting job: " + e.getMessage());
        }
    }
}

@Serdeable
record JobRequest(
        String namespace,
        String sourceImage,
        String sinkImage,
        Integer ttlSecondsAfterFinished,  // Opcional: tiempo en segundos para eliminar el job después de completar (default: 300)
        String configId,                   // Opcional: ID de configuración en la "base de datos" (default: "default")
        Boolean enableMonitoring           // Opcional: habilitar contenedor sidecar de monitoreo (default: false)
) {}

@Serdeable
record JobResponse(
        String jobName,
        String namespace,
        String message,
        boolean success
) {}

@Serdeable
record JobStatusResponse(
        String jobName,
        String namespace,
        int active,
        int succeeded,
        int failed
) {}

