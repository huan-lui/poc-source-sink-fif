#!/bin/bash

echo "🔄 Actualizando Orchestrator con Auto-limpieza TTL"
echo ""

# Colores
GREEN='\033[0;32m'
BLUE='\033[0;34m'
NC='\033[0m'

echo -e "${BLUE}[1/3]${NC} Compilando orchestrator con cambios..."
./gradlew :orchestrator:build -q

if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓${NC} Compilación exitosa"
else
    echo "❌ Error en compilación"
    exit 1
fi

echo ""
echo -e "${BLUE}[2/3]${NC} Limpiando jobs existentes (sin TTL)..."
kubectl delete jobs --all --ignore-not-found=true
echo -e "${GREEN}✓${NC} Jobs antiguos eliminados"

echo ""
echo -e "${BLUE}[3/3]${NC} Información de uso:"
echo ""
echo "El orchestrator ahora soporta auto-limpieza de jobs con TTL."
echo ""
echo "✨ Cambios implementados:"
echo "  • Jobs se eliminan automáticamente 5 minutos después de completar"
echo "  • TTL configurable por job"
echo "  • Ejemplos en orchestrator/requests.http"
echo ""
echo "📖 Para iniciar el orchestrator:"
echo "  ${BLUE}make run-orchestrator${NC}"
echo ""
echo "🧪 Para crear un job con TTL de 30 segundos (testing):"
echo '  curl -X POST http://localhost:8080/api/jobs/create \'
echo '    -H "Content-Type: application/json" \'
echo '    -d '"'"'{"namespace": "default", "sourceImage": "source:latest", "sinkImage": "sink:latest", "ttlSecondsAfterFinished": 30}'"'"
echo ""
echo "📚 Lee TTL_AUTOCLEANUP.md para más información"
echo ""
echo -e "${GREEN}✅ Actualización completa${NC}"

