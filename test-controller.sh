#!/bin/bash

set -e

echo "🧪 Testing FIFO Orchestrator with Controller Architecture"
echo ""

# Verificar que el orchestrator esté corriendo
if ! curl -s http://localhost:8080/health > /dev/null 2>&1; then
    echo "⚠️  Orchestrator no está corriendo en localhost:8080"
    echo ""
    echo "Inicia el orchestrator primero:"
    echo "  make run-orchestrator"
    exit 1
fi

echo "✅ Orchestrator está corriendo"
echo ""

# Test 1: Job con configId "small-test"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "📤 Test 1: Creando job con configId 'small-test'..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

RESPONSE=$(curl -s -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest",
    "configId": "small-test",
    "ttlSecondsAfterFinished": 30
  }')

echo "Response: $RESPONSE"
echo ""

JOB_NAME=$(echo $RESPONSE | grep -o '"jobName":"[^"]*"' | cut -d'"' -f4)

if [ -z "$JOB_NAME" ]; then
    echo "❌ No se pudo crear el job"
    exit 1
fi

echo "✅ Job creado: $JOB_NAME"
echo ""

# Esperar a que el pod esté listo
echo "⏳ Esperando a que el pod esté listo..."
sleep 3

POD_NAME=$(kubectl get pods -l job-name=$JOB_NAME -o jsonpath='{.items[0].metadata.name}' 2>/dev/null || echo "")

if [ -z "$POD_NAME" ]; then
    echo "⚠️  Pod aún no está creado, esperando más tiempo..."
    sleep 5
    POD_NAME=$(kubectl get pods -l job-name=$JOB_NAME -o jsonpath='{.items[0].metadata.name}')
fi

echo "✅ Pod: $POD_NAME"
echo ""

# Ver logs del init container
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "📋 Logs del Init Container (controller-init):"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
kubectl logs $POD_NAME -c controller-init 2>/dev/null || echo "⚠️  Init container aún no ha terminado"
echo ""

# Esperar un poco más para que source y sink procesen
echo "⏳ Esperando que source y sink procesen datos..."
sleep 5

# Ver configuración cargada
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "📝 Configuración cargada:"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "Source config:"
kubectl exec $POD_NAME -c source -- cat /config/source-config.json 2>/dev/null || echo "⚠️  No disponible aún"
echo ""
echo "Sink config:"
kubectl exec $POD_NAME -c sink -- cat /config/sink-config.json 2>/dev/null || echo "⚠️  No disponible aún"
echo ""

# Ver logs del source
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "📋 Logs del Source (primeras líneas):"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
kubectl logs $POD_NAME -c source 2>/dev/null | head -10 || echo "⚠️  Source aún no ha generado logs"
echo ""

# Ver estado
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "📊 Estado actual:"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "Source status:"
kubectl exec $POD_NAME -c source -- cat /status/source.status 2>/dev/null || echo "⚠️  No disponible aún"
echo ""
echo "Sink status:"
kubectl exec $POD_NAME -c sink -- cat /status/sink.status 2>/dev/null || echo "⚠️  No disponible aún"
echo ""

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "📤 Test 2: Creando job con monitoring habilitado..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

RESPONSE2=$(curl -s -X POST http://localhost:8080/api/jobs/create \
  -H "Content-Type: application/json" \
  -d '{
    "namespace": "default",
    "sourceImage": "source:latest",
    "sinkImage": "sink:latest",
    "configId": "medium-batch",
    "enableMonitoring": true,
    "ttlSecondsAfterFinished": 60
  }')

echo "Response: $RESPONSE2"
echo ""

JOB_NAME2=$(echo $RESPONSE2 | grep -o '"jobName":"[^"]*"' | cut -d'"' -f4)

if [ -z "$JOB_NAME2" ]; then
    echo "❌ No se pudo crear el segundo job"
else
    echo "✅ Job con monitoring creado: $JOB_NAME2"
    echo ""
    echo "⏳ Esperando a que el pod esté listo..."
    sleep 5

    POD_NAME2=$(kubectl get pods -l job-name=$JOB_NAME2 -o jsonpath='{.items[0].metadata.name}' 2>/dev/null || echo "")

    if [ -n "$POD_NAME2" ]; then
        echo "✅ Pod: $POD_NAME2"
        echo ""
        echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
        echo "👁️  Logs del Monitor (primeras líneas):"
        echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
        kubectl logs $POD_NAME2 -c controller-monitor 2>/dev/null | head -20 || echo "⚠️  Monitor aún no ha generado logs"
        echo ""
    fi
fi

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "✅ Tests completados"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo "📋 Ver todos los jobs:"
echo "   kubectl get jobs"
echo ""
echo "📋 Ver pods de un job específico:"
echo "   kubectl get pods -l job-name=$JOB_NAME"
echo ""
echo "📋 Ver logs completos:"
echo "   kubectl logs $POD_NAME -c controller-init"
echo "   kubectl logs $POD_NAME -c source"
echo "   kubectl logs $POD_NAME -c sink"
if [ -n "$POD_NAME2" ]; then
    echo "   kubectl logs $POD_NAME2 -c controller-monitor -f"
fi
echo ""
echo "🗑️  Limpiar jobs:"
echo "   kubectl delete job $JOB_NAME"
if [ -n "$JOB_NAME2" ]; then
    echo "   kubectl delete job $JOB_NAME2"
fi
echo ""

