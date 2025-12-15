#!/bin/bash

set -e

echo "🧪 Testing FIFO Orchestrator locally"
echo ""

# Verificar que el orchestrator esté corriendo
if ! curl -s http://localhost:8080 > /dev/null 2>&1; then
    echo "⚠️  Orchestrator no está corriendo en localhost:8080"
    echo ""
    echo "Inicia el orchestrator primero:"
    echo "  cd orchestrator"
    echo "  ../gradlew run"
    echo ""
    echo "O en otra terminal:"
    echo "  ./gradlew :orchestrator:run"
    exit 1
fi

echo "✅ Orchestrator está corriendo"
echo ""

# Crear un job
echo "📤 Creando job..."
RESPONSE=$(curl -s -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest"
  }')

echo "Response: $RESPONSE"
echo ""

# Extraer el nombre del job
JOB_NAME=$(echo $RESPONSE | grep -o '"jobName":"[^"]*"' | cut -d'"' -f4)

if [ -z "$JOB_NAME" ]; then
    echo "❌ No se pudo crear el job"
    exit 1
fi

echo "✅ Job creado: $JOB_NAME"
echo ""

# Esperar un momento
echo "⏳ Esperando 5 segundos..."
sleep 5

# Obtener estado del job
echo "📊 Obteniendo estado del job..."
STATUS=$(curl -s http://localhost:8080/api/jobs/status/default/$JOB_NAME)
echo "Status: $STATUS"
echo ""

# Ver el job en Kubernetes
echo "🔍 Job en Kubernetes:"
kubectl get job $JOB_NAME

echo ""
echo "📋 Pods del job:"
kubectl get pods -l job-name=$JOB_NAME

echo ""
echo "Para ver los logs:"
echo "  kubectl logs -l job-name=$JOB_NAME -c source"
echo "  kubectl logs -l job-name=$JOB_NAME -c sink"
echo ""
echo "Para eliminar el job:"
echo "  curl -X DELETE http://localhost:8080/api/jobs/default/$JOB_NAME"
echo "  o"
echo "  kubectl delete job $JOB_NAME"
echo ""

