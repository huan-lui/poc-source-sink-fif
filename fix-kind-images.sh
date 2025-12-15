#!/bin/bash

set -e

echo "🔧 Solucionando ImagePullBackOff en kind"
echo ""

# Colores
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

# 1. Construir las imágenes localmente
echo -e "${BLUE}[1/4]${NC} Construyendo imágenes Docker..."

cd source
docker build -t source:latest .
cd ..

cd sink
docker build -t sink:latest .
cd ..

echo -e "${GREEN}✓${NC} Imágenes construidas"

# 2. Verificar que las imágenes existen
echo ""
echo -e "${BLUE}[2/4]${NC} Verificando imágenes locales..."
docker images | grep -E "^(source|sink)" | grep latest

# 3. Cargar imágenes a kind
echo ""
echo -e "${BLUE}[3/4]${NC} Cargando imágenes al cluster kind..."

kind load docker-image source:latest --name fifo-cluster
kind load docker-image sink:latest --name fifo-cluster

echo -e "${GREEN}✓${NC} Imágenes cargadas en kind"

# 4. Verificar las imágenes en kind
echo ""
echo -e "${BLUE}[4/4]${NC} Verificando imágenes en kind..."

docker exec -it fifo-cluster-control-plane crictl images | grep -E "(source|sink)" || echo -e "${YELLOW}⚠${NC} Imágenes no listadas aún (puede ser normal)"

echo ""
echo -e "${GREEN}✅ Proceso completado${NC}"
echo ""
echo "Ahora puedes:"
echo "  1. Eliminar el job fallido: kubectl delete job --all"
echo "  2. Crear un nuevo job: ./test-orchestrator.sh"
echo ""

