# 🎯 START HERE - Primeros Pasos

Este archivo te guiará paso a paso para poner en marcha el proyecto Orchestrator.

## ⚡ Inicio Rápido (5 minutos)

### Paso 1: Verifica los requisitos

```bash
# Ejecuta el script de verificación
./verify-setup.sh
```

Si ves errores, sigue las instrucciones que te indica el script.

### Paso 2: Habilita Kubernetes

**Si usas macOS con Docker Desktop:**

1. Abre **Docker Desktop**
2. Haz click en el ícono ⚙️ (Settings)
3. Ve a la pestaña **Kubernetes**
4. Marca la casilla **"Enable Kubernetes"**
5. Click en **"Apply & Restart"**
6. Espera 2-3 minutos hasta que el ícono de Kubernetes esté verde ✅

**Verifica que funciona:**
```bash
kubectl cluster-info
# Deberías ver información sobre el cluster
```

### Paso 3: Build del proyecto

```bash
# Opción A: Usar el Makefile (recomendado)
make build

# Opción B: Usar Gradle directamente
./gradlew build
```

Este paso puede tomar 2-3 minutos la primera vez (descarga dependencias).

### Paso 4: Construye las imágenes Docker

```bash
make build-images
```

Esto construirá 4 imágenes:
- `source:latest` - Genera datos
- `sink:latest` - Consume datos
- `controller:latest` - Gestiona configuración y monitoreo
- `orchestrator:latest` - API REST para crear jobs

### Paso 5: Configura los permisos de Kubernetes

```bash
kubectl apply -f k8s/rbac.yaml
```

Deberías ver:
```
serviceaccount/job-orchestrator created
role.rbac.authorization.k8s.io/job-manager created
rolebinding.rbac.authorization.k8s.io/job-orchestrator-binding created
```

### Paso 6: Inicia el Orchestrator

Abre una terminal y ejecuta:

```bash
make run-orchestrator
```

O alternativamente:
```bash
./gradlew :orchestrator:run
```

Deberías ver algo como:
```
__  __ _                                  _   
|  \/  (_) ___ _ __ ___  _ __   __ _ _   _| |_ 
| |\/| | |/ __| '__/ _ \| '_ \ / _` | | | | __|
| |  | | | (__| | | (_) | | | | (_| | |_| | |_ 
|_|  |_|_|\___|_|  \___/|_| |_|\__,_|\__,_|\__|
  Micronaut (v4.2.1)

[main] INFO com.example.orchestrator.Application - Startup completed in 1234ms. Server Running: http://localhost:8080
```

✅ **¡El orchestrator está corriendo!**

### Paso 7: Prueba que funciona

**Abre OTRA terminal** (deja la anterior corriendo) y ejecuta:

```bash
# Test de health check
curl http://localhost:8080/health
```

Deberías ver:
```json
{
  "status": "UP",
  "message": "Orchestrator is running",
  ...
}
```

### Paso 8: Crea tu primer Job

```bash
curl -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest"
  }'
```

Deberías ver una respuesta como:
```json
{
  "jobName": "fifo-source-sink-1734287654321",
  "namespace": "default",
  "message": "Job created successfully",
  "success": true
}
```

### Paso 9: Verifica el Job en Kubernetes

```bash
# Ver el job creado
kubectl get jobs

# Ver los pods
kubectl get pods

# Ver logs del contenedor source
kubectl logs <pod-name> -c source

# Ver logs del contenedor sink  
kubectl logs <pod-name> -c sink
```

## 🎉 ¡Felicidades!

Has completado la configuración básica. El orchestrator está corriendo y has creado tu primer job de Kubernetes.

## 🔄 Próximos pasos

### Usar el script de testing automático

```bash
# En una terminal separada (con el orchestrator corriendo)
./test-orchestrator.sh
```

Este script:
- Crea un job automáticamente
- Muestra el estado
- Te indica cómo ver los logs

### Usar IntelliJ IDEA

1. Abre el proyecto en IntelliJ
2. En el panel superior derecho, selecciona "Run Orchestrator"
3. Click en el botón ▶️ (Run)
4. Usa el archivo `orchestrator/requests.http` para hacer requests

### Explorar la API

Abre `orchestrator/requests.http` en IntelliJ y verás ejemplos de:
- Health check
- Crear job
- Consultar estado
- Eliminar job

Puedes ejecutar cada request haciendo click en "Run" junto a cada uno.

## 📚 Documentación adicional

- **QUICKSTART.md** - Guía rápida de referencia
- **README.md** - Documentación completa del proyecto
- **orchestrator/README.md** - Detalles técnicos del orchestrator
- **IMPLEMENTATION_SUMMARY.md** - Resumen de implementación

## 🆘 Problemas comunes

### "Connection refused" al hacer curl

➡️ El orchestrator no está corriendo. Verifica la terminal donde lo ejecutaste.

### "Image not found" en Kubernetes

➡��� Construye las imágenes:
```bash
make build-images
```

### "Forbidden" al crear jobs

➡️ Aplica los permisos RBAC:
```bash
kubectl apply -f k8s/rbac.yaml
```

### Kubernetes no responde

➡️ Verifica que está habilitado en Docker Desktop:
```bash
kubectl cluster-info
```

### Puerto 8080 en uso

➡️ Mata el proceso que lo está usando:
```bash
lsof -ti:8080 | xargs kill -9
```

## 💡 Tips

- **Makefile**: Ejecuta `make help` para ver todos los comandos disponibles
- **Logs**: Agrega `-f` para seguir los logs en tiempo real: `kubectl logs -f <pod> -c source`
- **Limpiar**: Ejecuta `make clean` para eliminar jobs completados
- **Recompilar**: Si haces cambios en el código, para el orchestrator (Ctrl+C) y ejecuta `make run-orchestrator` de nuevo

## 📞 Comandos de un vistazo

```bash
# Verificar setup
./verify-setup.sh

# Build completo
make build && make build-images

# Iniciar orchestrator
make run-orchestrator

# Probar
./test-orchestrator.sh

# Ver jobs
kubectl get jobs

# Ver pods
kubectl get pods

# Limpiar
make clean
```

---

**¿Listo para producción?** Consulta el README.md para instrucciones sobre cómo desplegar el orchestrator en Kubernetes.

