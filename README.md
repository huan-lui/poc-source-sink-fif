# FIFO Source-Sink Orchestrator

Proyecto de ejemplo que demuestra la comunicación entre contenedores usando FIFO (named pipes) y orquestación con Kubernetes.

## 🚀 Quick Start

**¿Primera vez aquí?** Ejecuta esto:

```bash
./quick-start.sh
```

O sigue la guía detallada en **[START_HERE.md](START_HERE.md)** 📖

## Componentes

### 1. Source
Aplicación Java que escribe datos en un FIFO.

### 2. Sink
Aplicación Java que lee datos desde un FIFO.

### 3. Orchestrator (Nuevo)
Servicio Micronaut con Java 21 que orquesta la creación de jobs de Kubernetes para ejecutar Source y Sink.

- Framework: Micronaut 4.2.1
- Kubernetes Client: Fabric8 6.10.0
- API REST para crear, consultar y eliminar jobs

## Quick Start

### 1. Setup del entorno local

Ejecuta el script de configuración automática:

```bash
./setup-local-k8s.sh
```

Este script:
- Verifica que Docker y kubectl están instalados
- Detecta si Kubernetes está habilitado o instala kind
- Construye todas las imágenes Docker
- Carga las imágenes al cluster local (si usas kind)
- Aplica los permisos RBAC necesarios

### 2. Ejecutar el Orchestrator

**Opción A: Localmente (fuera de Kubernetes)**

```bash
cd orchestrator
../gradlew run
```

**Opción B: En Kubernetes**

```bash
kubectl apply -f k8s/orchestrator-deployment.yaml

# Esperar a que el pod esté ready
kubectl wait --for=condition=ready pod -l app=orchestrator --timeout=60s

# Port forward para acceder localmente
kubectl port-forward svc/orchestrator 8080:8080
```

### 3. Crear un Job

```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest"
  }'
```

El job se **auto-eliminará** automáticamente 5 minutos después de completarse (configurable).

### 4. Verificar el Job

```bash
# Ver jobs en Kubernetes
kubectl get jobs

# Ver pods
kubectl get pods

# Ver logs
kubectl logs <pod-name> -c source
kubectl logs <pod-name> -c sink
```

**Nota**: Los jobs se eliminan automáticamente después de completar gracias al TTL (Time To Live). Ver [TTL_AUTOCLEANUP.md](TTL_AUTOCLEANUP.md) para más detalles.

## API del Orchestrator

### POST /api/jobs/create
Crea un nuevo job de Kubernetes.

**Request:**
```json
{
  "namespace": "default",
  "sourceImage": "source:latest",
  "sinkImage": "sink:latest",
  "ttlSecondsAfterFinished": 300  // Opcional: tiempo para auto-eliminar (default: 300s = 5min)
}
```

**Response:**
```json
{
  "jobName": "fifo-source-sink-1734287654321",
  "namespace": "default",
  "message": "Job created successfully. Will be auto-deleted 300s after completion.",
  "success": true
}
```

**Parámetros**:
- `namespace`: Namespace de Kubernetes (default: "default")
- `sourceImage`: Imagen del contenedor source
- `sinkImage`: Imagen del contenedor sink  
- `ttlSecondsAfterFinished`: Segundos para auto-eliminar después de completar (default: 300)

### GET /api/jobs/status/{namespace}/{jobName}
Obtiene el estado de un job.

**Response:**
```json
{
  "jobName": "fifo-source-sink-1734287654321",
  "namespace": "default",
  "active": 0,
  "succeeded": 1,
  "failed": 0
}
```

### DELETE /api/jobs/{namespace}/{jobName}
Elimina un job.

## Arquitectura

```
┌─────────────────┐
│  HTTP Client    │
└────────┬────────┘
         │ POST /api/jobs/create
         ▼
┌─────────────────┐
│  Orchestrator   │
│   (Micronaut)   │
└────────┬────────┘
         │ Fabric8 K8s Client
         ▼
┌─────────────────┐
│  Kubernetes API │
└────────┬────────┘
         │ Creates Job
         ▼
┌─────────────────────────┐
│    Kubernetes Job       │
│  ┌─────────┐            │
│  │ Source  │──FIFO──▶   │
│  └─────────┘            │
│           ┌──────────┐  │
│           │   Sink   │  │
│           └──────────┘  │
└─────────────────────────┘
```

## Desarrollo

### Requisitos
- Java 21
- Docker Desktop con Kubernetes habilitado (o kind)
- kubectl

### Build

```bash
# Build todo el proyecto
./gradlew build

# Build solo orchestrator
./gradlew :orchestrator:build

# Build solo source
./gradlew :source:build

# Build solo sink
./gradlew :sink:build
```

### Testing local sin Kubernetes

Puedes usar docker-compose para probar source y sink:

```bash
docker-compose up
```

## Estructura del Proyecto

```
.
├── orchestrator/          # Servicio Micronaut que orquesta jobs
│   ├── src/
│   │   └── main/
│   │       └── java/com/example/orchestrator/
│   │           ├── Application.java
│   │           ├── controller/
│   │           │   └── JobController.java
│   │           └── service/
│   │               └── KubernetesJobService.java
│   └── build.gradle
├── source/               # App que escribe al FIFO
│   └── src/
├── sink/                 # App que lee del FIFO
│   └── src/
├── k8s/                  # Manifiestos de Kubernetes
│   ├── job.yaml
│   ├── rbac.yaml
│   └── orchestrator-deployment.yaml
└── setup-local-k8s.sh   # Script de setup automático
```

## Troubleshooting

### El cluster de Kubernetes no está disponible

**Docker Desktop:**
1. Abre Docker Desktop
2. Settings → Kubernetes → Enable Kubernetes
3. Apply & Restart

**kind:**
```bash
kind create cluster --name fifo-cluster
```

### Las imágenes no se encuentran en Kubernetes

**Para kind:**
```bash
kind load docker-image source:latest --name fifo-cluster
kind load docker-image sink:latest --name fifo-cluster
```

**Para Docker Desktop:**
Las imágenes locales deberían estar disponibles automáticamente.

### Error de permisos en Kubernetes

Aplica los permisos RBAC:
```bash
kubectl apply -f k8s/rbac.yaml
```

### Ver logs del orchestrator

**Si corre localmente:**
Los logs aparecerán en la consola.

**Si corre en Kubernetes:**
```bash
kubectl logs -l app=orchestrator -f
```

## Limpiar recursos

```bash
# Eliminar jobs completados
kubectl delete jobs --field-selector status.successful=1

# Eliminar el orchestrator
kubectl delete -f k8s/orchestrator-deployment.yaml

# Eliminar cluster kind (si usas kind)
kind delete cluster --name fifo-cluster
```

## 📚 Documentación

Este proyecto incluye documentación completa:

- **[START_HERE.md](START_HERE.md)** - Guía paso a paso para comenzar (¡EMPIEZA AQUÍ!)
- **[QUICKSTART.md](QUICKSTART.md)** - Referencia rápida para uso diario
- **[orchestrator/README.md](orchestrator/README.md)** - Documentación técnica detallada
- **[IMPLEMENTATION_SUMMARY.md](IMPLEMENTATION_SUMMARY.md)** - Resumen de implementación
- **[DOC_INDEX.md](DOC_INDEX.md)** - Índice completo de documentación

### Scripts útiles

- `./quick-start.sh` - Setup automático en un solo comando
- `./setup-local-k8s.sh` - Setup completo con opciones
- `./verify-setup.sh` - Verificar que todo está configurado
- `./test-orchestrator.sh` - Testing automático
- `make help` - Ver todos los comandos disponibles

## Licencia

MIT

