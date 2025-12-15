# ⏰ Auto-limpieza de Jobs en Kubernetes (TTL)

## 📌 Respuesta a tu Pregunta

**P: El job muestra "Succeeded". ¿Terminará en algún momento?**

**R: Sí, ahora SÍ se elimina automáticamente.** 

He implementado **TTL (Time To Live)** que elimina automáticamente los jobs completados después de un tiempo configurable (por defecto: 5 minutos).

## 🔧 Cómo Funciona

### TTL (Time To Live) en Kubernetes

Kubernetes tiene una característica llamada **TTL Controller** que elimina automáticamente los jobs después de que se completan.

**Configuración actual:**
- **Por defecto**: Jobs se eliminan 5 minutos (300 segundos) después de completar
- **Configurable**: Puedes especificar cualquier valor al crear el job

## 📊 Estados de un Job

```
Creando → Running → Succeeded → [Espera TTL] → Eliminado
                 ↓
              Failed → [Espera TTL] → Eliminado
```

1. **Running**: El job está ejecutándose
2. **Succeeded**: El job se completó exitosamente
3. **Espera TTL**: Kubernetes espera el tiempo configurado
4. **Eliminado**: El job y sus pods son eliminados automáticamente

## 🎯 Uso

### Opción 1: Default (5 minutos)

```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest"
  }'
```

**Resultado**: El job se eliminará automáticamente 5 minutos después de completar.

### Opción 2: TTL Personalizado

```bash
# Auto-eliminar después de 1 minuto
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest",
    "ttlSecondsAfterFinished": 60
  }'
```

### Opción 3: TTL Corto (Testing)

```bash
# Auto-eliminar después de 10 segundos
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest",
    "ttlSecondsAfterFinished": 10
  }'
```

## ⏱️ Timeline de Ejemplo

```
00:00 - Job creado
00:03 - Job completa (Succeeded)
00:03 - TTL empieza a contar (300s = 5min)
05:03 - Job eliminado automáticamente ✨
```

Con TTL de 10 segundos:
```
00:00 - Job creado
00:03 - Job completa (Succeeded)
00:03 - TTL empieza a contar (10s)
00:13 - Job eliminado automáticamente ✨
```

## 👀 Ver el Proceso en Tiempo Real

### 1. Crear un job con TTL corto

```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest",
    "ttlSecondsAfterFinished": 30
  }'
```

### 2. Observar en tiempo real

```bash
watch -n 1 kubectl get jobs,pods
```

Verás algo como:

```
# Mientras corre
NAME                             STATUS    COMPLETIONS   DURATION   AGE
job/fifo-source-sink-XXX         Running   0/1           2s         2s

NAME                             READY     STATUS    RESTARTS   AGE
pod/fifo-source-sink-XXX-yyy     2/2       Running   0          2s

# Cuando completa
NAME                             STATUS     COMPLETIONS   DURATION   AGE
job/fifo-source-sink-XXX         Complete   1/1           3s         5s

NAME                             READY     STATUS      RESTARTS   AGE
pod/fifo-source-sink-XXX-yyy     0/2       Completed   0          5s

# Después de 30 segundos... desaparece automáticamente
(vacío - el job fue eliminado)
```

## 🔍 Verificar el TTL Configurado

```bash
# Ver los detalles del job
kubectl get job <job-name> -o yaml | grep ttlSecondsAfterFinished
```

Salida:
```yaml
ttlSecondsAfterFinished: 300
```

## 💡 Casos de Uso

### Para Desarrollo (TTL corto)
```json
{
  "ttlSecondsAfterFinished": 30
}
```
- Útil para testing rápido
- Limpia el cluster rápidamente

### Para Staging (TTL medio)
```json
{
  "ttlSecondsAfterFinished": 300
}
```
- 5 minutos para revisar logs
- Balance entre limpieza y debuggability

### Para Producción (TTL largo)
```json
{
  "ttlSecondsAfterFinished": 3600
}
```
- 1 hora para análisis post-ejecución
- Tiempo suficiente para debugging si algo falla

### Sin Auto-limpieza (TTL = 0)
```json
{
  "ttlSecondsAfterFinished": 0
}
```
- El job NO se eliminará automáticamente
- Debes limpiarlo manualmente

## 🧹 Limpieza Manual (Si es necesario)

### Eliminar un job específico

```bash
kubectl delete job <job-name>
```

### Eliminar todos los jobs completados

```bash
kubectl delete jobs --field-selector status.successful=1
```

O usando el Makefile:

```bash
make clean
```

### Eliminar todos los jobs

```bash
kubectl delete job --all
```

## 📝 Ejemplos con requests.http

El archivo `orchestrator/requests.http` ahora incluye ejemplos:

```http
### Auto-delete after 10 seconds
POST http://localhost:8080/api/jobs/create
Content-Type: application/json

{
  "namespace": "default",
  "sourceImage": "source:latest",
  "sinkImage": "sink:latest",
  "ttlSecondsAfterFinished": 10
}
```

## 🎓 Entendiendo TTL

**TTL = Time To Live (Tiempo de Vida)**

- Es una característica de Kubernetes (no del orchestrator)
- El TTL Controller de Kubernetes se encarga de la eliminación
- El tiempo empieza a contar DESPUÉS de que el job completa (Succeeded o Failed)
- No afecta a jobs que están Running

## ⚙️ Configuración por Defecto

En `KubernetesJobService.java`:

```java
.withTtlSecondsAfterFinished(ttl)  // Default: 300 segundos (5 minutos)
```

## 🔄 Workflow Actualizado

```bash
# 1. Crear job
curl -X POST http://localhost:8080/api/jobs/create ...

# Respuesta:
# {
#   "jobName": "fifo-source-sink-XXX",
#   "message": "Job created successfully. Will be auto-deleted 300s after completion."
# }

# 2. Ver el job corriendo
kubectl get jobs

# 3. Esperar...el job se ejecuta

# 4. Job completa
kubectl get jobs
# STATUS: Complete

# 5. Después de TTL (5min)...el job desaparece automáticamente
kubectl get jobs
# (vacío o sin el job anterior)
```

## ✅ Beneficios

1. **No necesitas limpiar manualmente** - Todo automático
2. **Cluster limpio** - No acumulas jobs viejos
3. **Configurable** - Ajustas según necesidad
4. **Best Practice** - Patrón recomendado por Kubernetes

## 🚨 Importante

- **Ver logs antes de que se elimine**: Si necesitas los logs, consúltalos antes de que expire el TTL
- **TTL mínimo recomendado**: 30 segundos (para dar tiempo a ver el resultado)
- **Producción**: Usa TTL más largos (1 hora o más) para debugging

---

**Implementado**: Diciembre 2024  
**Feature**: Auto-limpieza de Jobs con TTL configurable ✅

