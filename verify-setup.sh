#!/bin/bash

echo "🔍 Verificando el setup del proyecto FIFO Orchestrator"
echo ""

# Colores
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

check_command() {
    if command -v $1 &> /dev/null; then
        echo -e "${GREEN}✓${NC} $1 instalado"
        return 0
    else
        echo -e "${RED}✗${NC} $1 no encontrado"
        return 1
    fi
}

check_k8s() {
    if kubectl cluster-info &> /dev/null; then
        echo -e "${GREEN}✓${NC} Kubernetes cluster accesible"
        return 0
    else
        echo -e "${RED}✗${NC} Kubernetes cluster no accesible"
        return 1
    fi
}

# Verificar herramientas
echo "Verificando herramientas necesarias..."
check_command java
check_command docker
check_command kubectl
check_command curl

echo ""
echo "Verificando Java version..."
java -version 2>&1 | head -n 1

echo ""
echo "Verificando Docker..."
docker --version

echo ""
echo "Verificando Kubernetes..."
check_k8s

echo ""
echo "Verificando estructura del proyecto..."
if [ -d "orchestrator/src/main/java" ]; then
    echo -e "${GREEN}✓${NC} Estructura de orchestrator presente"
else
    echo -e "${RED}✗${NC} Estructura de orchestrator no encontrada"
fi

if [ -f "orchestrator/build.gradle" ]; then
    echo -e "${GREEN}✓${NC} build.gradle de orchestrator presente"
else
    echo -e "${RED}✗${NC} build.gradle de orchestrator no encontrado"
fi

if [ -f "k8s/rbac.yaml" ]; then
    echo -e "${GREEN}✓${NC} RBAC configuration presente"
else
    echo -e "${RED}✗${NC} RBAC configuration no encontrada"
fi

echo ""
echo "Verificando imágenes Docker..."
if docker images | grep -q "source.*latest"; then
    echo -e "${GREEN}✓${NC} Imagen source:latest construida"
else
    echo -e "${YELLOW}⚠${NC} Imagen source:latest no encontrada (ejecuta: make build-images)"
fi

if docker images | grep -q "sink.*latest"; then
    echo -e "${GREEN}✓${NC} Imagen sink:latest construida"
else
    echo -e "${YELLOW}⚠${NC} Imagen sink:latest no encontrada (ejecuta: make build-images)"
fi

echo ""
echo "Verificando compilación del orchestrator..."
if [ -f "orchestrator/build/libs/orchestrator-1.0.0.jar" ]; then
    echo -e "${GREEN}✓${NC} JAR del orchestrator construido"
else
    echo -e "${YELLOW}⚠${NC} JAR del orchestrator no encontrado (ejecuta: make build)"
fi

echo ""
echo "═══════════════════════════════════════════════════"
echo ""
echo "Next steps:"
echo ""
echo "1. Si faltan imágenes Docker:"
echo "   ${YELLOW}make build-images${NC}"
echo ""
echo "2. Si falta el JAR del orchestrator:"
echo "   ${YELLOW}make build${NC}"
echo ""
echo "3. Para iniciar el orchestrator:"
echo "   ${YELLOW}make run-orchestrator${NC}"
echo ""
echo "4. Para probar el sistema completo:"
echo "   ${YELLOW}make test${NC}"
echo ""

