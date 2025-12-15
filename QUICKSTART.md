# 🚀 Guía Rápida - FIFO Orchestrator

## Setup Inicial (Solo una vez)

### 1. Habilitar Kubernetes en Docker Desktop

**Si usas Docker Desktop:**

1. Abre **Docker Desktop**
2. Ve a **Settings** → **Kubernetes**
3. Marca **"Enable Kubernetes"**
4. Click **"Apply & Restart"**
5. Espera a que el ícono de Kubernetes esté verde

**Si usas kind:**

```bash
# Crear cluster (si no existe)
kind create cluster --name fifo-cluster

# Verificar
kubectl cluster-info
```

### 2. Construir y cargar imágenes

**Para kind (IMPORTANTE):**

```bash
# Opción A: Todo en uno
make build-images-kind

# Opción B: Manual
make build-images
make load-images-kind
```

**Para Docker Desktop:**

```bash
make build-images
```

### 3. Configurar permisos

```bash
kubectl apply -f k8s/rbac.yaml
```

## Uso Diario

### Opción 1: Ejecutar orchestrator LOCALMENTE (Recomendado para desarrollo)

```bash
# Terminal 1: Iniciar el orchestrator
make run-orchestrator
# o
./gradlew :orchestrator:run

# Terminal 2: Crear un job
make test
# o
./test-orchestrator.sh
```

### Opción 2: Ejecutar orchestrator EN KUBERNETES

```bash
# 1. Desplegar el orchestrator
make deploy-k8s

# 2. Port forward para acceder localmente
make port-forward

# 3. En otra terminal, crear un job
make test
```

## Comandos Útiles

```bash
# Ver ayuda del Makefile
make help

# Compilar todo
make build

# Construir imágenes Docker
make build-images

# Ver jobs en Kubernetes
kubectl get jobs

# Ver pods
kubectl get pods

# Ver logs de un pod (fuente)
kubectl logs <pod-name> -c source

# Ver logs de un pod (sink)
kubectl logs <pod-name> -c sink

# Limpiar jobs completados
make clean
```

## Crear un Job Manualmente

```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest"
  }'
```

## Verificar Estado de un Job

```bash
# Reemplaza JOB_NAME con el nombre del job obtenido al crearlo
curl http://localhost:8080/api/jobs/status/default/JOB_NAME
```

## Troubleshooting

### ❌ "ImagePullBackOff" en kind

Este es el error más común con kind. Las imágenes DEBEN cargarse explícitamente:

```bash
# Solución rápida
./fix-kind-images.sh

# O manualmente
make build-images-kind

# Luego elimina el job fallido y crea uno nuevo
kubectl delete job --all
make test
```

### ❌ "connection refused" al crear un job

- Verifica que el orchestrator esté corriendo: `curl http://localhost:8080/health`
- Si usas K8s, verifica el port-forward: `make port-forward`

### ❌ "image not found" en Kubernetes

**Para kind (SOLUCIÓN):**
```bash
make build-images-kind
```

**Para Docker Desktop:**
```bash
make build-images
```

### ❌ Kubernetes no responde

```bash
kubectl cluster-info
kubectl get nodes
```

Si no funciona, verifica Docker Desktop → Kubernetes.

## Estructura de Archivos Importante

```
.
├── Makefile                    # Comandos útiles
├── setup-local-k8s.sh          # Setup inicial
├── test-orchestrator.sh        # Script de testing
├── orchestrator/
│   ├── src/main/java/...       # Código Java
│   ├── src/main/resources/     # Configuración
│   └── requests.http           # Ejemplos de requests
└── k8s/
    ├── rbac.yaml               # Permisos
    ├── job.yaml                # Template del job
    └── orchestrator-deployment.yaml
```

## Workflow Típico de Desarrollo

1. **Hacer cambios** en el código del orchestrator
2. **Recompilar**: `make build`
3. **Reiniciar** el orchestrator (Ctrl+C y `make run-orchestrator`)
4. **Probar**: `make test` o usar `requests.http` en IntelliJ
5. **Ver logs** de los jobs en Kubernetes: `kubectl get pods` y `kubectl logs`

## Next Steps

- Modifica `JobController.java` para añadir más endpoints
- Personaliza el job template en `KubernetesJobService.java`
- Añade persistencia de resultados con volumes
- Implementa webhooks para notificaciones de jobs completados

