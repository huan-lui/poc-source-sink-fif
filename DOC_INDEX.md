# 📚 Índice de Documentación

Guía de navegación para toda la documentación del proyecto FIFO Orchestrator.

## 🎯 Para empezar

1. **[START_HERE.md](START_HERE.md)** ⭐ **EMPIEZA AQUÍ**
   - Guía paso a paso para configurar y ejecutar el proyecto por primera vez
   - Incluye verificación de requisitos y troubleshooting básico

2. **[QUICKSTART.md](QUICKSTART.md)**
   - Referencia rápida para uso diario
   - Comandos más comunes
   - Workflow típico de desarrollo

## 📖 Documentación completa

3. **[README.md](README.md)**
   - Visión general del proyecto completo
   - Arquitectura del sistema
   - Explicación de cada componente (source, sink, orchestrator)
   - Casos de uso
   - Comandos avanzados

4. **[orchestrator/README.md](orchestrator/README.md)**
   - Documentación técnica detallada del módulo orchestrator
   - Configuración de Kubernetes local (Docker Desktop / kind)
   - API endpoints explicados
   - Permisos y RBAC
   - Despliegue en Kubernetes

5. **[IMPLEMENTATION_SUMMARY.md](IMPLEMENTATION_SUMMARY.md)**
   - Resumen técnico de lo que se ha implementado
   - Arquitectura detallada con diagramas
   - Tecnologías utilizadas
   - Lista completa de características
   - Próximos pasos sugeridos

6. **[TTL_AUTOCLEANUP.md](TTL_AUTOCLEANUP.md)** ⏰ **NUEVO**
   - Explicación de la auto-limpieza de jobs
   - Configuración de TTL (Time To Live)
   - Ejemplos de uso
   - Best practices

7. **[TROUBLESHOOTING_KIND.md](TROUBLESHOOTING_KIND.md)**
   - Solución para ImagePullBackOff en kind
   - Guía completa para trabajar con kind

8. **[PRODUCTION_DEPLOYMENT.md](PRODUCTION_DEPLOYMENT.md)**
   - Guía para despliegue en producción

## 🛠️ Archivos de configuración

- **[Makefile](Makefile)** - Comandos útiles (ejecuta `make help`)
- **[docker-compose.yml](docker-compose.yml)** - Para testing sin Kubernetes
- **[k8s/rbac.yaml](k8s/rbac.yaml)** - Permisos de Kubernetes
- **[k8s/job.yaml](k8s/job.yaml)** - Template del job
- **[k8s/orchestrator-deployment.yaml](k8s/orchestrator-deployment.yaml)** - Deployment del orchestrator

## 🔧 Scripts útiles

- **[setup-local-k8s.sh](setup-local-k8s.sh)** - Setup automático completo
- **[verify-setup.sh](verify-setup.sh)** - Verificar configuración
- **[test-orchestrator.sh](test-orchestrator.sh)** - Testing automático

## 💻 Código fuente

### Orchestrator (Java 21 + Micronaut)

```
orchestrator/src/main/java/com/example/orchestrator/
├── Application.java              # Clase principal
├── controller/
│   ├── JobController.java        # API REST para jobs
│   └── HealthController.java     # Health check
└── service/
    └── KubernetesJobService.java # Lógica de Kubernetes
```

### Source y Sink

- **[source/src/main/java/com/example/source/SourceApp.java](source/src/main/java/com/example/source/SourceApp.java)** - Escribe al FIFO
- **[sink/src/main/java/com/example/sink/SinkApp.java](sink/src/main/java/com/example/sink/SinkApp.java)** - Lee del FIFO

## 🔍 Navegación por tarea

### Quiero configurar el proyecto por primera vez
👉 Lee [START_HERE.md](START_HERE.md)

### Quiero entender cómo funciona el sistema
👉 Lee [README.md](README.md) sección "Arquitectura"

### Quiero saber qué endpoints hay disponibles
👉 Lee [orchestrator/README.md](orchestrator/README.md) sección "API Endpoints"  
👉 O abre [orchestrator/requests.http](orchestrator/requests.http) en IntelliJ

### Quiero desplegar en Kubernetes
👉 Lee [orchestrator/README.md](orchestrator/README.md) sección "Permisos de Kubernetes"

### Quiero ver ejemplos de uso
👉 Lee [QUICKSTART.md](QUICKSTART.md)  
👉 O ejecuta `./test-orchestrator.sh`

### Quiero saber qué tecnologías se usan
👉 Lee [IMPLEMENTATION_SUMMARY.md](IMPLEMENTATION_SUMMARY.md) sección "Tecnologías"

### Tengo un problema
👉 Lee [START_HERE.md](START_HERE.md) sección "Problemas comunes"  
👉 O ejecuta `./verify-setup.sh`

### Quiero contribuir o extender el proyecto
👉 Lee [IMPLEMENTATION_SUMMARY.md](IMPLEMENTATION_SUMMARY.md) sección "Próximos Pasos Sugeridos"

## 📊 Diagrama de flujo de lectura

```
¿Primera vez?
     │
     ├─ Sí ──────────────────────────> START_HERE.md
     │                                       │
     │                                       ↓
     │                                  Configurar
     │                                       │
     │                                       ↓
     │                                  QUICKSTART.md
     │                                       │
     └─ No ──────────────────────────> QUICKSTART.md
                                             │
                                             ↓
                              ¿Necesitas más detalles?
                                             │
                                    ├─ Sí ──┴─ No
                                    ↓         │
                               README.md      ↓
                                    │      Continuar
                                    ↓      trabajando
                    IMPLEMENTATION_SUMMARY.md
```

## 🎓 Glosario de archivos

| Archivo | Propósito | Cuándo leerlo |
|---------|-----------|---------------|
| START_HERE.md | Tutorial paso a paso | Primera vez |
| QUICKSTART.md | Referencia rápida | Uso diario |
| README.md | Documentación completa | Para entender el proyecto |
| orchestrator/README.md | Detalles técnicos | Para desarrollo |
| IMPLEMENTATION_SUMMARY.md | Resumen técnico | Para arquitectura |
| DOC_INDEX.md | Este archivo | Para navegar la docs |

## 💡 Tips de navegación

- **En IntelliJ IDEA**: Cmd+Click (Mac) o Ctrl+Click (Windows) en los links para abrirlos
- **En terminal**: Usa `cat archivo.md` o `less archivo.md` para leer
- **En GitHub**: Los links funcionan automáticamente en el navegador

## 🆘 Ayuda rápida

```bash
# Ver comandos disponibles
make help

# Verificar que todo está bien
./verify-setup.sh

# Iniciar el proyecto
make run-orchestrator

# Probar que funciona
./test-orchestrator.sh
```

---

**Última actualización**: Diciembre 2024  
**Versión**: 1.0.0

