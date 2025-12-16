# Controller Module

El **Controller** es un componente clave que implementa el patrón Init Container + Sidecar para gestionar configuraciones centralizadas y monitoreo opcional.

## Modos de Operación

### 1. Init Mode (`MODE=init`)

Se ejecuta como **init container** antes que source y sink.

**Responsabilidades:**
- Lee `CONFIG_ID` de environment variable
- Consulta la "base de datos" de configuraciones (mock in-memory)
- Genera archivos JSON de configuración en `/config/`
- Termina exitosamente para permitir que los containers principales inicien

**Ejemplo de ejecución:**
```bash
docker run --rm \
  -e MODE=init \
  -e CONFIG_ID=small-test \
  -v $(pwd)/config:/config \
  controller:latest
```

**Output esperado:**
```
=================================================
Controller starting in mode: init
=================================================

🔧 INIT MODE: Loading configuration from database
Config ID: small-test
📊 Querying configuration database...
✅ Configuration loaded:
   Source: {"dataSource":"test-small","pageSize":100,"maxPages":1}
   Sink: {"outputPath":"/output/small-test.jsonl","flushInterval":50}

📝 Configuration files written:
   /config/source-config.json
   /config/sink-config.json

✅ Init complete. Source and Sink containers can now start.
```

### 2. Monitor Mode (`MODE=monitor`)

Se ejecuta como **sidecar container** junto con source y sink.

**Responsabilidades:**
- Monitorea archivos de estado en `/status/`
- Loguea cambios de estado cada 2 segundos
- Termina cuando ambos source y sink completan (status = "done" o "error")

**Ejemplo de ejecución:**
```bash
docker run --rm \
  -e MODE=monitor \
  -v $(pwd)/status:/status \
  controller:latest
```

**Output esperado:**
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
[Sun Dec 15 12:35:00 UTC 2024] Still monitoring... (check #10)
...
✅ Both source and sink have completed. Monitor exiting.
```

## Configuraciones Disponibles

Las configuraciones están definidas en `ControllerApp.java`:

| Config ID | Descripción | Source Config | Sink Config |
|-----------|-------------|---------------|-------------|
| `small-test` | Testing pequeño | 1 página, 100 registros | `/output/small-test.jsonl`, flush cada 50 |
| `medium-batch` | Batch mediano | 5 páginas, 500 registros | `/output/medium-batch.jsonl`, flush cada 250 |
| `large-production` | Producción grande | 100 páginas, 1000 registros | `/output/production-data.jsonl`, flush cada 1000 |
| `default` | Default | 3 páginas, 1000 registros | `/output/output.jsonl`, flush cada 1000 |

## Añadir Nuevas Configuraciones

1. Edita `src/main/java/com/example/controller/ControllerApp.java`
2. Añade una nueva entrada en el bloque `static`:

```java
CONFIG_DATABASE.put("mi-config", new Configuration(
    new SourceConfig("mi-fuente", 2000, 10),
    new SinkConfig("/output/mi-salida.jsonl", 500)
));
```

3. Reconstruye la imagen:
```bash
./gradlew :controller:build
docker build -t controller:latest ./controller
kind load docker-image controller:latest --name fifo-cluster
```

4. Úsala en tus jobs:
```json
{
  "configId": "mi-config"
}
```

## Build

```bash
# Local build
./gradlew :controller:build

# Docker image
docker build -t controller:latest ./controller

# Load to kind
kind load docker-image controller:latest --name fifo-cluster
```

## Testing Local

### Test Init Mode

```bash
# Crear directorio temporal
mkdir -p /tmp/controller-test/config

# Ejecutar en modo init
docker run --rm \
  -e MODE=init \
  -e CONFIG_ID=small-test \
  -v /tmp/controller-test/config:/config \
  controller:latest

# Ver archivos generados
cat /tmp/controller-test/config/source-config.json
cat /tmp/controller-test/config/sink-config.json
```

### Test Monitor Mode

```bash
# Crear directorio temporal con archivos de estado
mkdir -p /tmp/controller-test/status

# Crear archivos de estado de prueba
echo '{"status":"running","recordsWritten":100}' > /tmp/controller-test/status/source.status
echo '{"status":"running","recordsRead":50}' > /tmp/controller-test/status/sink.status

# Ejecutar en modo monitor
docker run --rm \
  -e MODE=monitor \
  -v /tmp/controller-test/status:/status \
  controller:latest
```

## Estructura de Archivos

```
controller/
├── build.gradle                    # Configuración de build
├── Dockerfile                      # Imagen Docker
├── README.md                       # Esta documentación
└── src/
    └── main/
        └── java/
            └── com/
                └── example/
                    └── controller/
                        └── ControllerApp.java  # Aplicación principal
```

## Integracion con Kubernetes

El controller se usa automáticamente cuando creas un job con `configId`:

```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "configId": "medium-batch",
    "enableMonitoring": true
  }'
```

Kubernetes creará:
1. Init container: `controller-init` (MODE=init)
2. Main containers: `source`, `sink`
3. Sidecar (opcional): `controller-monitor` (MODE=monitor)

## Futuras Mejoras

- [ ] Conectar a base de datos real (PostgreSQL, MongoDB)
- [ ] API REST para CRUD de configuraciones
- [ ] Validación de configuraciones con JSON Schema
- [ ] Cifrado de configuraciones sensibles
- [ ] Caché de configuraciones
- [ ] Webhooks para notificaciones
- [ ] Métricas de monitoreo (Prometheus)

