# 🚀 Despliegue en Producción

Guía para desplegar el Orchestrator en un entorno de producción (EKS, GKE, AKS, etc.).

## Pre-requisitos

- Cluster de Kubernetes en producción
- `kubectl` configurado con acceso al cluster
- Docker registry (ECR, GCR, Docker Hub, etc.)
- Permisos para crear recursos en Kubernetes

## 1. Build y Push de Imágenes

### Source
```bash
cd source
docker build -t <YOUR_REGISTRY>/source:v1.0.0 .
docker push <YOUR_REGISTRY>/source:v1.0.0
```

### Sink
```bash
cd sink
docker build -t <YOUR_REGISTRY>/sink:v1.0.0 .
docker push <YOUR_REGISTRY>/sink:v1.0.0
```

### Orchestrator
```bash
cd orchestrator
../gradlew build
docker build -t <YOUR_REGISTRY>/orchestrator:v1.0.0 .
docker push <YOUR_REGISTRY>/orchestrator:v1.0.0
```

## 2. Configurar Variables de Entorno

Actualiza `k8s/orchestrator-deployment.yaml`:

```yaml
# ... existing config ...
spec:
  containers:
  - name: orchestrator
    image: <YOUR_REGISTRY>/orchestrator:v1.0.0  # Actualizar
    imagePullPolicy: Always  # Cambiar a Always
    # ... rest of config ...
```

## 3. Aplicar RBAC

```bash
kubectl apply -f k8s/rbac.yaml -n <YOUR_NAMESPACE>
```

## 4. Desplegar el Orchestrator

```bash
kubectl apply -f k8s/orchestrator-deployment.yaml -n <YOUR_NAMESPACE>
```

## 5. Verificar el Despliegue

```bash
# Ver el pod
kubectl get pods -n <YOUR_NAMESPACE> -l app=orchestrator

# Ver logs
kubectl logs -n <YOUR_NAMESPACE> -l app=orchestrator -f

# Ver el servicio
kubectl get svc -n <YOUR_NAMESPACE> orchestrator
```

## 6. Exponer el Servicio

### Opción A: Ingress (Recomendado)

Crea un Ingress para exponer el servicio:

```yaml
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: orchestrator-ingress
  namespace: <YOUR_NAMESPACE>
  annotations:
    kubernetes.io/ingress.class: nginx
    cert-manager.io/cluster-issuer: letsencrypt-prod
spec:
  tls:
  - hosts:
    - orchestrator.yourdomain.com
    secretName: orchestrator-tls
  rules:
  - host: orchestrator.yourdomain.com
    http:
      paths:
      - path: /
        pathType: Prefix
        backend:
          service:
            name: orchestrator
            port:
              number: 8080
```

```bash
kubectl apply -f ingress.yaml
```

### Opción B: LoadBalancer

El servicio ya está configurado como LoadBalancer. Obtén la IP externa:

```bash
kubectl get svc orchestrator -n <YOUR_NAMESPACE>
```

## 7. Configuraciones de Producción

### 7.1 Recursos (CPU/Memoria)

Actualiza `k8s/orchestrator-deployment.yaml`:

```yaml
resources:
  requests:
    memory: "256Mi"
    cpu: "250m"
  limits:
    memory: "512Mi"
    cpu: "500m"
```

### 7.2 Replicas

Para alta disponibilidad:

```yaml
spec:
  replicas: 3  # Cambiar de 1 a 3
```

### 7.3 Readiness y Liveness Probes

Añadir al deployment:

```yaml
livenessProbe:
  httpGet:
    path: /health
    port: 8080
  initialDelaySeconds: 30
  periodSeconds: 10
readinessProbe:
  httpGet:
    path: /health
    port: 8080
  initialDelaySeconds: 10
  periodSeconds: 5
```

### 7.4 Variables de Entorno

```yaml
env:
- name: MICRONAUT_ENVIRONMENTS
  value: production
- name: KUBERNETES_NAMESPACE
  valueFrom:
    fieldRef:
      fieldPath: metadata.namespace
```

## 8. Seguridad

### 8.1 Image Pull Secret

Si tu registry es privado:

```bash
kubectl create secret docker-registry regcred \
  --docker-server=<YOUR_REGISTRY> \
  --docker-username=<USERNAME> \
  --docker-password=<PASSWORD> \
  -n <YOUR_NAMESPACE>
```

Actualiza el deployment:

```yaml
imagePullSecrets:
- name: regcred
```

### 8.2 Network Policies

Crear una NetworkPolicy para limitar el tráfico:

```yaml
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: orchestrator-network-policy
  namespace: <YOUR_NAMESPACE>
spec:
  podSelector:
    matchLabels:
      app: orchestrator
  policyTypes:
  - Ingress
  - Egress
  ingress:
  - from:
    - namespaceSelector:
        matchLabels:
          name: ingress-nginx
    ports:
    - protocol: TCP
      port: 8080
  egress:
  - to:
    - namespaceSelector: {}
    ports:
    - protocol: TCP
      port: 6443  # Kubernetes API
```

## 9. Monitoreo

### 9.1 Logs

Usar un agregador de logs como:
- ELK Stack
- Fluentd + Elasticsearch
- CloudWatch (AWS)
- Cloud Logging (GCP)

### 9.2 Métricas

Integrar con Prometheus:

Añadir a `build.gradle`:
```groovy
implementation("io.micronaut.micrometer:micronaut-micrometer-registry-prometheus")
```

Configurar en `application.yml`:
```yaml
micronaut:
  metrics:
    enabled: true
    export:
      prometheus:
        enabled: true
        step: PT1M
```

## 10. CI/CD Pipeline

### Ejemplo con GitHub Actions

`.github/workflows/deploy.yml`:

```yaml
name: Deploy to Production

on:
  push:
    branches: [ main ]

jobs:
  deploy:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v2
    
    - name: Set up JDK 21
      uses: actions/setup-java@v2
      with:
        java-version: '21'
        distribution: 'temurin'
    
    - name: Build with Gradle
      run: ./gradlew :orchestrator:build
    
    - name: Configure AWS credentials
      uses: aws-actions/configure-aws-credentials@v1
      with:
        aws-access-key-id: ${{ secrets.AWS_ACCESS_KEY_ID }}
        aws-secret-access-key: ${{ secrets.AWS_SECRET_ACCESS_KEY }}
        aws-region: us-east-1
    
    - name: Login to Amazon ECR
      id: login-ecr
      uses: aws-actions/amazon-ecr-login@v1
    
    - name: Build and push images
      env:
        ECR_REGISTRY: ${{ steps.login-ecr.outputs.registry }}
        IMAGE_TAG: ${{ github.sha }}
      run: |
        docker build -t $ECR_REGISTRY/orchestrator:$IMAGE_TAG ./orchestrator
        docker push $ECR_REGISTRY/orchestrator:$IMAGE_TAG
    
    - name: Update kubeconfig
      run: |
        aws eks update-kubeconfig --name prod-cluster --region us-east-1
    
    - name: Deploy to EKS
      run: |
        kubectl set image deployment/orchestrator \
          orchestrator=$ECR_REGISTRY/orchestrator:$IMAGE_TAG \
          -n production
```

## 11. Rollback

Si algo sale mal:

```bash
# Ver historial de deployments
kubectl rollout history deployment/orchestrator -n <YOUR_NAMESPACE>

# Rollback a la versión anterior
kubectl rollout undo deployment/orchestrator -n <YOUR_NAMESPACE>

# Rollback a una versión específica
kubectl rollout undo deployment/orchestrator --to-revision=2 -n <YOUR_NAMESPACE>
```

## 12. Backup y Disaster Recovery

### Backup de Configuración

```bash
# Exportar toda la configuración
kubectl get all,configmaps,secrets,ingress -n <YOUR_NAMESPACE> -o yaml > backup.yaml
```

### Velero para Backups

Instalar Velero para backups automáticos del cluster.

## 13. Troubleshooting en Producción

### Ver logs
```bash
kubectl logs -n <YOUR_NAMESPACE> deployment/orchestrator --tail=100 -f
```

### Describir pod
```bash
kubectl describe pod -n <YOUR_NAMESPACE> -l app=orchestrator
```

### Entrar al pod
```bash
kubectl exec -it -n <YOUR_NAMESPACE> deployment/orchestrator -- /bin/sh
```

### Ver eventos
```bash
kubectl get events -n <YOUR_NAMESPACE> --sort-by='.lastTimestamp'
```

## 14. Checklist de Producción

- [ ] Imágenes pusheadas al registry
- [ ] RBAC aplicado
- [ ] Deployment aplicado
- [ ] Recursos (CPU/Memory) configurados
- [ ] Replicas para HA (mínimo 3)
- [ ] Probes configurados
- [ ] Ingress/LoadBalancer configurado
- [ ] TLS/SSL configurado
- [ ] Network Policies aplicadas
- [ ] Monitoreo configurado
- [ ] Logs centralizados
- [ ] Backups configurados
- [ ] CI/CD pipeline configurado
- [ ] Documentación actualizada
- [ ] Runbook creado para el equipo

## 15. Contactos y Soporte

Documenta aquí:
- Equipo responsable
- Canales de comunicación
- Escalación de incidentes
- Documentación adicional

---

**Última actualización**: Diciembre 2024  
**Versión**: 1.0.0

