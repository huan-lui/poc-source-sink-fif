# 📋 Configuraciones Disponibles

## Configuraciones Predefinidas

El controller tiene 4 configuraciones predefinidas en su "base de datos" mock:

### 1. `small-test` - Testing Pequeño

**Uso:** Desarrollo y testing rápido

**Source Config:**
```json
{
  "dataSource": "test-small",
  "pageSize": 100,
  "maxPages": 1
}
```

**Sink Config:**
```json
{
  "outputPath": "/output/small-test.jsonl",
  "flushInterval": 50
}
```

**Total de registros:** 100 (1 página × 100)  
**Tiempo estimado:** ~0.2 segundos

**Ejemplo:**
```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "configId": "small-test",
    "ttlSecondsAfterFinished": 30
  }'
```

---

### 2. `medium-batch` - Batch Mediano

**Uso:** Testing y desarrollo con dataset moderado

**Source Config:**
```json
{
  "dataSource": "batch-medium",
  "pageSize": 500,
  "maxPages": 5
}
```

**Sink Config:**
```json
{
  "outputPath": "/output/medium-batch.jsonl",
  "flushInterval": 250
}
```

**Total de registros:** 2,500 (5 páginas × 500)  
**Tiempo estimado:** ~1 segundo

**Ejemplo:**
```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "configId": "medium-batch",
    "enableMonitoring": true,
    "ttlSecondsAfterFinished": 60
  }'
```

---

### 3. `large-production` - Producción Grande

**Uso:** Simulación de carga de producción

**Source Config:**
```json
{
  "dataSource": "production-api",
  "pageSize": 1000,
  "maxPages": 100
}
```

**Sink Config:**
```json
{
  "outputPath": "/output/production-data.jsonl",
  "flushInterval": 1000
}
```

**Total de registros:** 100,000 (100 páginas × 1000)  
**Tiempo estimado:** ~20 segundos

**Ejemplo:**
```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "configId": "large-production",
    "enableMonitoring": true,
    "ttlSecondsAfterFinished": 300
  }'
```

---

### 4. `default` - Configuración por Defecto

**Uso:** Cuando no se especifica configId

**Source Config:**
```json
{
  "dataSource": "mock",
  "pageSize": 1000,
  "maxPages": 3
}
```

**Sink Config:**
```json
{
  "outputPath": "/output/output.jsonl",
  "flushInterval": 1000
}
```

**Total de registros:** 3,000 (3 páginas × 1000)  
**Tiempo estimado:** ~0.6 segundos

**Ejemplo:**
```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest"
  }'
```

---

## Añadir Nueva Configuración

1. Edita `controller/src/main/java/com/example/controller/ControllerApp.java`

2. Añade en el bloque `static {}`:

```java
CONFIG_DATABASE.put("mi-nueva-config", new Configuration(
    new SourceConfig(
        "mi-data-source",  // dataSource
        2000,              // pageSize
        10                 // maxPages
    ),
    new SinkConfig(
        "/output/mi-output.jsonl",  // outputPath
        500                          // flushInterval
    )
));
```

3. Rebuild:
```bash
./gradlew :controller:build
docker build -t controller:latest ./controller
kind load docker-image controller:latest --name fifo-cluster
```

4. Úsala:
```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "configId": "mi-nueva-config"
  }'
```

---

## Propiedades de Configuración

### Source Config

| Propiedad | Tipo | Descripción | Ejemplo |
|-----------|------|-------------|---------|
| `dataSource` | string | Identificador de la fuente de datos | `"production-api"`, `"staging-db"` |
| `pageSize` | int | Número de registros por página | `100`, `1000`, `5000` |
| `maxPages` | int | Número máximo de páginas a procesar | `1`, `10`, `100` |

### Sink Config

| Propiedad | Tipo | Descripción | Ejemplo |
|-----------|------|-------------|---------|
| `outputPath` | string | Ruta completa del archivo de salida | `"/output/data.jsonl"` |
| `flushInterval` | int | Cada cuántos registros hacer flush | `100`, `1000`, `10000` |

---

## Casos de Uso por Configuración

### `small-test`
- ✅ Unit tests
- ✅ Verificación rápida de cambios
- ✅ Debugging
- ✅ CI/CD pipelines

### `medium-batch`
- ✅ Integration tests
- ✅ Desarrollo y validación
- ✅ Demos
- ✅ Testing de performance básico

### `large-production`
- ✅ Load testing
- ✅ Simulación de producción
- ✅ Benchmarking
- ✅ Testing de recursos (CPU, memoria)

### `default`
- ✅ Uso general
- ✅ Cuando no necesitas configuración específica
- ✅ Backward compatibility

---

## Tips

💡 **Para debugging rápido:** Usa `small-test` con `enableMonitoring: true`

💡 **Para ver el progreso:** Siempre habilita monitoring en jobs grandes:
```json
{
  "configId": "large-production",
  "enableMonitoring": true
}
```

💡 **TTL recomendado:**
- `small-test`: 30 segundos
- `medium-batch`: 60 segundos
- `large-production`: 300 segundos (5 minutos)

💡 **Flush interval:**
- Valores bajos (50-100): Más seguro pero más lento
- Valores altos (5000-10000): Más rápido pero menos seguro si falla

---

## Futuro: Base de Datos Real

Cuando se conecte a una base de datos real, las configuraciones se podrán:

- ✅ Crear dinámicamente vía API
- ✅ Modificar sin rebuild
- ✅ Versionar
- ✅ Compartir entre equipos
- ✅ Validar con JSON Schema
- ✅ Auditar cambios

**Ejemplo de tabla:**
```sql
CREATE TABLE job_configurations (
    config_id VARCHAR(50) PRIMARY KEY,
    source_config JSONB NOT NULL,
    sink_config JSONB NOT NULL,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);
```

