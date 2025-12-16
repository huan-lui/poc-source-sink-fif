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
        return createFifoJob(namespace, sourceImage, sinkImage, 300, "default", false);
    }

    public Job createFifoJob(String namespace, String sourceImage, String sinkImage, Integer ttlSecondsAfterFinished) {
        return createFifoJob(namespace, sourceImage, sinkImage, ttlSecondsAfterFinished, "default", false);
    }

    public Job createFifoJob(String namespace, String sourceImage, String sinkImage,
                             Integer ttlSecondsAfterFinished, String configId, boolean enableMonitoring) {
        String jobName = "fifo-source-sink-" + System.currentTimeMillis();

        int ttl = (ttlSecondsAfterFinished != null && ttlSecondsAfterFinished > 0) ? ttlSecondsAfterFinished : 300;

        LOG.info("Creating Kubernetes job: {} in namespace: {} with TTL: {}s, configId: {}, monitoring: {}",
                jobName, namespace, ttl, configId, enableMonitoring);

        // Define shared volumes
        Volume pipesVolume = new VolumeBuilder()
                .withName("pipes")
                .withNewEmptyDir()
                .endEmptyDir()
                .build();

        Volume configVolume = new VolumeBuilder()
                .withName("config")
                .withNewEmptyDir()
                .endEmptyDir()
                .build();

        Volume statusVolume = new VolumeBuilder()
                .withName("status")
                .withNewEmptyDir()
                .endEmptyDir()
                .build();

        // Define the init container (controller in init mode)
        Container initContainer = new ContainerBuilder()
                .withName("controller-init")
                .withImage("controller:latest")
                .withImagePullPolicy("IfNotPresent")
                .withEnv(
                    new EnvVarBuilder().withName("MODE").withValue("init").build(),
                    new EnvVarBuilder().withName("CONFIG_ID").withValue(configId).build()
                )
                .withVolumeMounts(
                    new VolumeMountBuilder().withName("config").withMountPath("/config").build()
                )
                .build();

        // Define the source container
        Container sourceContainer = new ContainerBuilder()
                .withName("source")
                .withImage(sourceImage)
                .withImagePullPolicy("IfNotPresent")
                .withVolumeMounts(
                    new VolumeMountBuilder().withName("pipes").withMountPath("/pipes").build(),
                    new VolumeMountBuilder().withName("config").withMountPath("/config").build(),
                    new VolumeMountBuilder().withName("status").withMountPath("/status").build()
                )
                .build();

        // Define the sink container
        Container sinkContainer = new ContainerBuilder()
                .withName("sink")
                .withImage(sinkImage)
                .withImagePullPolicy("IfNotPresent")
                .withVolumeMounts(
                    new VolumeMountBuilder().withName("pipes").withMountPath("/pipes").build(),
                    new VolumeMountBuilder().withName("config").withMountPath("/config").build(),
                    new VolumeMountBuilder().withName("status").withMountPath("/status").build()
                )
                .build();

        // Optionally add monitoring sidecar
        java.util.List<Container> containers = new java.util.ArrayList<>();
        containers.add(sourceContainer);
        containers.add(sinkContainer);

        if (enableMonitoring) {
            Container monitorContainer = new ContainerBuilder()
                    .withName("controller-monitor")
                    .withImage("controller:latest")
                    .withImagePullPolicy("IfNotPresent")
                    .withEnv(
                        new EnvVarBuilder().withName("MODE").withValue("monitor").build()
                    )
                    .withVolumeMounts(
                        new VolumeMountBuilder().withName("status").withMountPath("/status").build()
                    )
                    .build();
            containers.add(monitorContainer);
            LOG.info("Monitoring sidecar enabled for job: {}", jobName);
        }

        // Build the job
        Job job = new JobBuilder()
                .withNewMetadata()
                    .withName(jobName)
                    .withNamespace(namespace)
                .endMetadata()
                .withNewSpec()
                    .withTtlSecondsAfterFinished(ttl)
                    .withBackoffLimit(0)
                    .withNewTemplate()
                        .withNewSpec()
                            .withRestartPolicy("Never")
                            .withVolumes(pipesVolume, configVolume, statusVolume)
                            .withInitContainers(initContainer)
                            .withContainers(containers)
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

