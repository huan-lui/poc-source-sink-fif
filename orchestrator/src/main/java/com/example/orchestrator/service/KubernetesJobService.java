package com.example.orchestrator.service;

import io.fabric8.kubernetes.api.model.*;
import io.fabric8.kubernetes.api.model.batch.v1.Job;
import io.fabric8.kubernetes.api.model.batch.v1.JobBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Singleton
public class KubernetesJobService {

    private static final Logger LOG = LoggerFactory.getLogger(KubernetesJobService.class);

    private final KubernetesClient kubernetesClient;

    public KubernetesJobService() {
        this.kubernetesClient = new KubernetesClientBuilder().build();
    }

    public Job createFifoJob(String namespace, String sourceImage, String sinkImage) {
        return createFifoJob(namespace, sourceImage, sinkImage, 300); // Default: 5 minutos
    }

    public Job createFifoJob(String namespace, String sourceImage, String sinkImage, Integer ttlSecondsAfterFinished) {
        String jobName = "fifo-source-sink-" + System.currentTimeMillis();

        int ttl = (ttlSecondsAfterFinished != null && ttlSecondsAfterFinished > 0) ? ttlSecondsAfterFinished : 300;

        LOG.info("Creating Kubernetes job: {} in namespace: {} with TTL: {}s", jobName, namespace, ttl);

        // Define the shared volume
        Volume pipesVolume = new VolumeBuilder()
                .withName("pipes")
                .withNewEmptyDir()
                .endEmptyDir()
                .build();

        // Define the source container
        Container sourceContainer = new ContainerBuilder()
                .withName("source")
                .withImage(sourceImage)
                .withImagePullPolicy("IfNotPresent")
                .withVolumeMounts(new VolumeMountBuilder()
                        .withName("pipes")
                        .withMountPath("/pipes")
                        .build())
                .build();

        // Define the sink container
        Container sinkContainer = new ContainerBuilder()
                .withName("sink")
                .withImage(sinkImage)
                .withImagePullPolicy("IfNotPresent")
                .withVolumeMounts(new VolumeMountBuilder()
                        .withName("pipes")
                        .withMountPath("/pipes")
                        .build())
                .build();

        // Build the job
        Job job = new JobBuilder()
                .withNewMetadata()
                    .withName(jobName)
                    .withNamespace(namespace)
                .endMetadata()
                .withNewSpec()
                    .withTtlSecondsAfterFinished(ttl)  // Elimina el job después de completar
                    .withBackoffLimit(0)  // No reintentar si falla
                    .withNewTemplate()
                        .withNewSpec()
                            .withRestartPolicy("Never")
                            .withVolumes(pipesVolume)
                            .withContainers(sourceContainer, sinkContainer)
                        .endSpec()
                    .endTemplate()
                .endSpec()
                .build();

        // Create the job in Kubernetes
        Job createdJob = kubernetesClient.batch().v1().jobs()
                .inNamespace(namespace)
                .resource(job)
                .create();

        LOG.info("Job created successfully: {}", createdJob.getMetadata().getName());

        return createdJob;
    }

    public Job getJobStatus(String namespace, String jobName) {
        return kubernetesClient.batch().v1().jobs()
                .inNamespace(namespace)
                .withName(jobName)
                .get();
    }

    public boolean deleteJob(String namespace, String jobName) {
        LOG.info("Deleting job: {} in namespace: {}", jobName, namespace);
        return kubernetesClient.batch().v1().jobs()
                .inNamespace(namespace)
                .withName(jobName)
                .delete()
                .size() > 0;
    }
}

