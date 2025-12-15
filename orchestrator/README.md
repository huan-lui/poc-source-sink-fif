# Orchestrator - Kubernetes Job Manager

Este módulo es un servicio Micronaut que orquesta la creación de jobs de Kubernetes para ejecutar los contenedores source y sink.

## Requisitos

- Java 21
- Docker Desktop con Kubernetes habilitado (o kind/minikube)
- kubectl configurado

## Configuración de Kubernetes Local

### Opción 1: Docker Desktop (Recomendado para macOS)

1. Abre Docker Desktop
2. Ve a Settings → Kubernetes
3. Marca "Enable Kubernetes"
4. Click "Apply & Restart"

Verifica que esté funcionando:
```bash
kubectl cluster-info
kubectl get nodes
```

### Opción 2: kind (Kubernetes in Docker)

Si prefieres usar kind:

```bash
# Instalar kind
brew install kind

# Crear cluster local
kind create cluster --name fifo-cluster

# Verificar
kubectl cluster-info --context kind-fifo-cluster
```

## Build y ejecución local

### 1. Compilar el proyecto

```bash
# Desde la raíz del proyecto
./gradlew :orchestrator:build

# O solo el módulo orchestrator
cd orchestrator
../gradlew build
```

### 2. Ejecutar la aplicación

```bash
# Opción 1: Con Gradle
./gradlew :orchestrator:run

# Opción 2: Con el JAR directamente
java -jar orchestrator/build/libs/orchestrator-1.0.0.jar
```

La aplicación estará disponible en `http://localhost:8080`

### 3. Build de imágenes Docker (source y sink)

Antes de crear jobs, necesitas tener las imágenes disponibles:

```bash
# Build source
cd source
docker build -t source:latest .

# Build sink
cd ../sink
docker build -t sink:latest .

# Para kind, cargar las imágenes al cluster:
kind load docker-image source:latest --name fifo-cluster
kind load docker-image sink:latest --name fifo-cluster
```

Para Docker Desktop, las imágenes ya estarán disponibles.

## API Endpoints

### Crear un Job

```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest"
  }'
```

Respuesta:
```json
{
  "jobName": "fifo-source-sink-1734287654321",
  "namespace": "default",
  "message": "Job created successfully",
  "success": true
}
```

### Obtener el estado de un Job

```bash
curl http://localhost:8080/api/jobs/status/default/fifo-source-sink-1734287654321
```

Respuesta:
```json
{
  "jobName": "fifo-source-sink-1734287654321",
  "namespace": "default",
  "active": 0,
  "succeeded": 1,
  "failed": 0
}
```

### Eliminar un Job

```bash
curl -X DELETE http://localhost:8080/api/jobs/default/fifo-source-sink-1734287654321
```

## Monitorear Jobs en Kubernetes

```bash
# Ver todos los jobs
kubectl get jobs

# Ver detalles de un job específico
kubectl describe job fifo-source-sink-1734287654321

# Ver logs de los pods
kubectl get pods
kubectl logs <pod-name> -c source
kubectl logs <pod-name> -c sink

# Limpiar jobs completados
kubectl delete jobs --field-selector status.successful=1
```

## Permisos de Kubernetes

Para ejecutar en un cluster real (no local), necesitarás crear un ServiceAccount con los permisos adecuados:

```yaml
apiVersion: v1
kind: ServiceAccount
metadata:
  name: job-orchestrator
  namespace: default
---
apiVersion: rbac.authorization.k8s.io/v1
kind: Role
metadata:
  name: job-manager
  namespace: default
rules:
- apiGroups: ["batch"]
  resources: ["jobs"]
  verbs: ["get", "list", "create", "delete"]
- apiGroups: [""]
  resources: ["pods"]
  verbs: ["get", "list"]
---
apiVersion: rbac.authorization.k8s.io/v1
kind: RoleBinding
metadata:
  name: job-orchestrator-binding
  namespace: default
roleRef:
  apiGroup: rbac.authorization.k8s.io
  kind: Role
  name: job-manager
subjects:
- kind: ServiceAccount
  name: job-orchestrator
  namespace: default
```

## Desarrollo

La aplicación usa:
- **Micronaut 4.2.1** - Framework
- **Fabric8 Kubernetes Client 6.10.0** - Cliente de Kubernetes
- **Java 21** - Runtime

### Estructura del proyecto

```
orchestrator/
├── src/main/java/com/example/orchestrator/
│   ├── Application.java                 # Main class
│   ├── controller/
│   │   └── JobController.java           # REST endpoints
│   └── service/
│       └── KubernetesJobService.java    # Lógica de Kubernetes
└── src/main/resources/
    ├── application.yml                   # Configuración de Micronaut
    └── logback.xml                       # Configuración de logs
```

## Troubleshooting

### Error: "Forbidden: pods is forbidden"

Necesitas configurar los permisos de RBAC correctamente (ver sección de Permisos).

### Las imágenes no se encuentran

Para Docker Desktop:
- Asegúrate de que las imágenes están construidas localmente
- Usa `imagePullPolicy: Never` o `IfNotPresent`

Para kind:
- Carga las imágenes con `kind load docker-image <image-name>`

### El orchestrator no puede conectarse a Kubernetes

Verifica que tu `~/.kube/config` esté configurado correctamente:
```bash
kubectl config current-context
kubectl config view
```

