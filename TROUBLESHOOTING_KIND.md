# 🔧 Solución para ImagePullBackOff en kind

## Problema

Cuando usas **kind** (Kubernetes in Docker), aunque construyas las imágenes localmente con Docker, Kubernetes no puede encontrarlas porque kind tiene su propio registro interno de imágenes.

## Síntomas

```bash
kubectl get pods
# NAME                                   READY   STATUS             RESTARTS   AGE
# fifo-source-sink-xxxxx                 0/2     ImagePullBackOff   0          5m
```

## Causa

kind corre en su propio contenedor Docker aislado. Las imágenes que construyes localmente no están automáticamente disponibles dentro del cluster kind.

## Solución Rápida

### Opción 1: Script Automático (Recomendado)

```bash
./fix-kind-images.sh
```

Este script:
1. Construye las imágenes `source:latest` y `sink:latest`
2. Las carga en el cluster kind
3. Verifica que estén disponibles

### Opción 2: Con Makefile

```bash
make build-images-kind
```

### Opción 3: Manual

```bash
# 1. Construir las imágenes
docker build -t source:latest ./source
docker build -t sink:latest ./sink

# 2. Cargar las imágenes en kind
kind load docker-image source:latest --name fifo-cluster
kind load docker-image sink:latest --name fifo-cluster

# 3. Verificar
docker exec -it fifo-cluster-control-plane crictl images | grep -E "(source|sink)"
```

## Después de Cargar las Imágenes

### 1. Eliminar jobs fallidos

```bash
kubectl delete job --all
```

### 2. Asegúrate de que el orchestrator esté corriendo

```bash
# Si no está corriendo
make run-orchestrator
```

### 3. Crear un nuevo job

```bash
# Con el script de testing
./test-orchestrator.sh

# O manualmente
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest"
  }'
```

### 4. Verificar que funciona

```bash
# Ver el estado del job
kubectl get jobs

# Ver los pods
kubectl get pods

# Debería mostrar:
# NAME                         READY   STATUS    RESTARTS   AGE
# fifo-source-sink-xxxxx       2/2     Running   0          10s
```

### 5. Ver los logs

```bash
# Obtener el nombre del pod
POD_NAME=$(kubectl get pods -l job-name --no-headers -o custom-columns=":metadata.name" | head -1)

# Ver logs del source
kubectl logs $POD_NAME -c source

# Ver logs del sink
kubectl logs $POD_NAME -c sink
```

## Mejoras Implementadas

### 1. imagePullPolicy en KubernetesJobService

El código ahora usa `imagePullPolicy: IfNotPresent` que le dice a Kubernetes que use la imagen local si está disponible:

```java
Container sourceContainer = new ContainerBuilder()
    .withName("source")
    .withImage(sourceImage)
    .withImagePullPolicy("IfNotPresent")  // ��� Importante para kind
    .withVolumeMounts(...)
    .build();
```

### 2. Script fix-kind-images.sh

Un script todo-en-uno que:
- Construye las imágenes
- Las carga en kind
- Verifica que estén disponibles

### 3. Comando make build-images-kind

Makefile actualizado con un comando específico para kind que hace todo en un paso.

## Prevención

**Cada vez que hagas cambios en source o sink:**

```bash
# Opción 1: Rápida
make build-images-kind

# Opción 2: Script
./fix-kind-images.sh
```

## Verificación

Para verificar que las imágenes están cargadas en kind:

```bash
# Listar imágenes dentro del nodo de kind
docker exec -it fifo-cluster-control-plane crictl images

# Buscar específicamente source y sink
docker exec -it fifo-cluster-control-plane crictl images | grep -E "(source|sink)"
```

Deberías ver algo como:

```
docker.io/library/sink      latest    eb4ea2f833bd7    316MB
docker.io/library/source    latest    7cfc2b597f2e4    318MB
```

## Diferencia con Docker Desktop

Con **Docker Desktop Kubernetes**, las imágenes locales están automáticamente disponibles. Con **kind**, necesitas cargarlas explícitamente.

| Acción | Docker Desktop | kind |
|--------|----------------|------|
| Construir imagen | `docker build -t source:latest .` | `docker build -t source:latest .` |
| Disponible en K8s | ✅ Automático | ❌ NO - Requiere `kind load` |
| Cargar en cluster | No necesario | `kind load docker-image source:latest` |

## Comandos de Referencia Rápida

```bash
# Construir y cargar (TODO EN UNO)
make build-images-kind

# Verificar imágenes en kind
docker exec -it fifo-cluster-control-plane crictl images | grep -E "(source|sink)"

# Limpiar jobs fallidos
kubectl delete job --all

# Crear nuevo job
./test-orchestrator.sh

# Ver estado
kubectl get pods -w

# Ver logs
kubectl logs <pod-name> -c source
kubectl logs <pod-name> -c sink
```

## Workflow Completo con kind

1. **Primera vez (Setup)**
   ```bash
   kind create cluster --name fifo-cluster
   kubectl apply -f k8s/rbac.yaml
   make build-images-kind
   ```

2. **Iniciar orchestrator**
   ```bash
   make run-orchestrator
   ```

3. **Crear job**
   ```bash
   ./test-orchestrator.sh
   ```

4. **Después de cambios en source/sink**
   ```bash
   make build-images-kind
   kubectl delete job --all
   ./test-orchestrator.sh
   ```

## Notas Adicionales

- Las imágenes cargadas en kind persisten entre reinicios del cluster
- Si eliminas y recreas el cluster, necesitas volver a cargar las imágenes
- El comando `kind load` es idempotente - puedes ejecutarlo múltiples veces
- Si cambias el código de source/sink, DEBES volver a cargar las imágenes

---

**Última actualización**: Diciembre 2024  
**Problema resuelto**: ImagePullBackOff en kind ✅

