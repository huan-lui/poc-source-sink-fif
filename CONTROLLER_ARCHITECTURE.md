# 🎛️ Controller Architecture - Init Container + Sidecar Pattern

## Arquitectura

Esta POC implementa el patrón **Init Container + Sidecar Controller** para gestionar configuraciones centralizadas y monitoreo opcional.

```
┌─────────────────────────────────────────────────────────────┐
│                         Kubernetes Job                       │
├─────────────────────────────────────────────────────────────┤
│                                                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │ Init Container: controller-init (MODE=init)          │   │
│  │ • Lee CONFIG_ID de env var                           │   │
│  │ • Consulta "base de datos" (mock in-memory)          │   │
│  │ • Escribe /config/source-config.json                 │   │
│  │ • Escribe /config/sink-config.json                   │   │
│  └──────────────────────────────────────────────────────┘   │
│                          ↓                                    │
│  ┌───────────────────┬────────────────┬───────────────────┐ │
│  │ source            │ sink           │ controller-monitor│ │
│  │                   │                │ (opcional)        │ │
│  ├───────────────────┼────────────────┼───────────────────┤ │
│  │ Lee config de:    │ Lee config de: │ MODE=monitor      │ │
│  │ /config/          │ /config/       │                   │ │
│  │ source-config.json│ sink-config.   │ Lee:              │ │
│  │                   │ json           │ /status/*.status  │ │
│  │                   │                │                   │ │
│  │ Escribe datos a:  │ Lee datos de:  │ Loguea progreso   │ │
│  │ /pipes/fifo       │ /pipes/fifo    │ cada 2s           │ │
│  │                   │                │                   │ │
│  │ Escribe status:   │ Escribe status:│ Termina cuando    │ │
│  │ /status/          │ /status/       │ ambos completan   │ │
│  │ source.status     │ sink.status    │                   │ │
│  └───────────────────┴────────────────┴───────────────────┘ │
│                                                               │
│  Volúmenes compartidos (emptyDir):                           │
│  • pipes  → Para FIFO entre source y sink                    │
│  • config → Archivos JSON de configuración                   │
│  • status → Archivos JSON de estado                          │
└─────────────────────────────────────────────────────────────┘
```

## Componentes

### 1. Controller (Init Mode)

**Imagen:** `controller:latest`  
**Environment:** `MODE=init`, `CONFIG_ID=<id>`

**Responsabilidades:**
- Simular consulta a base de datos usando CONFIG_ID
- Generar archivos de configuración JSON para source y sink
- Terminar exitosamente para permitir que los containers principales inicien

**Configuraciones disponibles en la "DB":**
- `small-test`: 1 página, 100 registros
- `medium-batch`: 5 páginas, 500 registros
- `large-production`: 100 páginas, 1000 registros
- `default`: Configuración por defecto

### 2. Source Container

**Imagen:** `source:latest`

**Configuración (priority order):**
1. Archivo: `/config/source-config.json` (creado por controller)
2. Env var: `SOURCE_CONFIG` (backward compatibility)
3. Defaults: dataSource="mock", pageSize=1000, maxPages=3

**Outputs:**
- Datos: stdout → pipe → sink
- Estado: `/status/source.status` (JSON)

**Estado JSON:**
```json
{
  "currentPage": 2,
  "recordsWritten": 2000,
  "status": "running",
  "message": "Fetching page 2",
  "timestamp": 1734287654321
}
```

### 3. Sink Container

**Imagen:** `sink:latest`

**Configuración (priority order):**
1. Archivo: `/config/sink-config.json` (creado por controller)
2. Env var: `SINK_CONFIG` (backward compatibility)
3. Defaults: outputPath="/output/output.jsonl", flushInterval=1000

**Outputs:**
- Archivo: según outputPath
- Estado: `/status/sink.status` (JSON)

**Estado JSON:**
```json
{
  "recordsRead": 1500,
  "status": "running",
  "message": "Flushed at 1000 records",
  "timestamp": 1734287655000
}
```

### 4. Controller (Monitor Mode) - Opcional

**Imagen:** `controller:latest`  
**Environment:** `MODE=monitor`

**Responsabilidades:**
- Leer `/status/source.status` y `/status/sink.status` cada 2s
- Loguear cambios de estado
- Terminar cuando ambos source y sink estén en estado "done" o "error"

## Uso

### Request Básico (sin config centralizada)

```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest"
  }'
```

Usa `configId: "default"` implícitamente.

### Request con ConfigId

```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest",
    "configId": "small-test"
  }'
```

El controller-init cargará la configuración "small-test" de la base de datos mock.

### Request con Monitoring Habilitado

```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest",
    "configId": "medium-batch",
    "enableMonitoring": true,
    "ttlSecondsAfterFinished": 60
  }'
```

Incluye un sidecar que monitorea y loguea el progreso.

## Verificación

### 1. Ver los Pods del Job

```bash
JOB_NAME=<nombre-del-job>
kubectl get pods -l job-name=$JOB_NAME
```

### 2. Ver logs del Init Container

```bash
POD_NAME=<nombre-del-pod>
kubectl logs $POD_NAME -c controller-init
```

Deberías ver:
```
=================================================
Controller starting in mode: init
=================================================

🔧 INIT MODE: Loading configuration from database
Config ID: medium-batch
📊 Querying configuration database...
✅ Configuration loaded:
   Source: {"dataSource":"batch-medium","pageSize":500,"maxPages":5}
   Sink: {"outputPath":"/output/medium-batch.jsonl","flushInterval":250}

📝 Configuration files written:
   /config/source-config.json
   /config/sink-config.json

✅ Init complete. Source and Sink containers can now start.
```

### 3. Ver logs del Source

```bash
kubectl logs $POD_NAME -c source
```

Deberías ver:
```
📖 Loading configuration from /config/source-config.json
Source configuration:
  dataSource: batch-medium
  pageSize: 500
  maxPages: 5

✓ Page 1 complete (500 records)
✓ Page 2 complete (500 records)
...
```

### 4. Ver logs del Monitor (si está habilitado)

```bash
kubectl logs $POD_NAME -c controller-monitor -f
```

Deberías ver:
```
=================================================
Controller starting in mode: monitor
=================================================

👁️  MONITOR MODE: Watching for status updates
Monitoring:
   /status/source.status
   /status/sink.status

[Sun Dec 15 12:34:56 UTC 2024] SOURCE: {currentPage=1, recordsWritten=500, status=running, ...}
[Sun Dec 15 12:34:58 UTC 2024] SINK: {recordsRead=500, status=running, ...}
...
[Sun Dec 15 12:35:10 UTC 2024] SOURCE: {currentPage=5, recordsWritten=2500, status=done, ...}
[Sun Dec 15 12:35:11 UTC 2024] SINK: {recordsRead=2500, status=done, ...}

✅ Both source and sink have completed. Monitor exiting.
👋 Monitor shutting down gracefully.
```

### 5. Ver archivos de configuración dentro del Pod

```bash
kubectl exec $POD_NAME -c source -- cat /config/source-config.json
kubectl exec $POD_NAME -c sink -- cat /config/sink-config.json
```

### 6. Ver archivos de estado

```bash
kubectl exec $POD_NAME -c source -- cat /status/source.status
kubectl exec $POD_NAME -c sink -- cat /status/sink.status
```

## Añadiendo Nuevas Configuraciones a la "Database"

Edita `controller/src/main/java/com/example/controller/ControllerApp.java`:

```java
static {
    // ... existing configs ...
    
    CONFIG_DATABASE.put("mi-nueva-config", new Configuration(
        new SourceConfig("mi-fuente", 2000, 10),
        new SinkConfig("/output/mi-salida.jsonl", 500)
    ));
}
```

Reconstruye y recarga:
```bash
make build-images-kind
```

Usa la nueva config:
```json
{
  "configId": "mi-nueva-config"
}
```

## Ventajas de esta Arquitectura

✅ **Configuración Centralizada**: Un solo configId en lugar de múltiples parámetros  
✅ **Sin límites de tamaño**: Los archivos JSON no tienen límite como las env vars  
✅ **Reutilizable**: Múltiples jobs pueden usar el mismo configId  
✅ **Monitoreo Opcional**: Habilita el sidecar solo cuando lo necesites  
✅ **Backward Compatible**: Sigue funcionando con env vars  
✅ **Debugging Fácil**: Los archivos de config y status son inspeccionables  
✅ **Escalable**: Fácil añadir más propiedades de configuración  

## Próximos Pasos

- [ ] Conectar a una base de datos real (PostgreSQL, MongoDB, etc.)
- [ ] Añadir validación de configId antes de crear el job
- [ ] Implementar API para CRUD de configuraciones
- [ ] Usar ConfigMaps de Kubernetes en lugar de base de datos
- [ ] Añadir webhooks para notificar cuando jobs completan
- [ ] Persistir los archivos de estado en un volumen persistente

