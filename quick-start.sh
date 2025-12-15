#!/bin/bash

# Script de inicio rápido - Ejecuta todo lo necesario para empezar

set -e

echo "╔═══════════════════════════════════════════════════════════════╗"
echo "║          🚀 FIFO Orchestrator - Quick Start                  ║"
echo "╚═══════════════════════════════════════════════════════════════╝"
echo ""

# Colores
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Paso 1: Verificar requisitos básicos
echo -e "${BLUE}[1/5]${NC} Verificando requisitos..."
if ! command -v docker &> /dev/null; then
    echo -e "${RED}✗ Docker no está instalado${NC}"
    echo "Por favor instala Docker Desktop desde: https://www.docker.com/products/docker-desktop"
    exit 1
fi

if ! command -v java &> /dev/null; then
    echo -e "${RED}✗ Java no está instalado${NC}"
    echo "Por favor instala Java 21"
    exit 1
fi

echo -e "${GREEN}✓ Docker y Java encontrados${NC}"

# Paso 2: Verificar Kubernetes
echo ""
echo -e "${BLUE}[2/5]${NC} Verificando Kubernetes..."
if ! kubectl cluster-info &> /dev/null; then
    echo -e "${YELLOW}⚠ Kubernetes no está disponible${NC}"
    echo ""
    echo "Por favor habilita Kubernetes en Docker Desktop:"
    echo "  1. Abre Docker Desktop"
    echo "  2. Settings → Kubernetes"
    echo "  3. Enable Kubernetes"
    echo "  4. Apply & Restart"
    echo ""
    read -p "Presiona Enter cuando Kubernetes esté listo..."

    if ! kubectl cluster-info &> /dev/null; then
        echo -e "${RED}✗ Kubernetes todavía no está disponible${NC}"
        exit 1
    fi
fi

echo -e "${GREEN}✓ Kubernetes está listo${NC}"

# Paso 3: Build del proyecto
echo ""
echo -e "${BLUE}[3/5]${NC} Compilando el proyecto..."
./gradlew :orchestrator:build -q

if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Proyecto compilado correctamente${NC}"
else
    echo -e "${RED}✗ Error al compilar${NC}"
    exit 1
fi

# Paso 4: Construir imágenes Docker
echo ""
echo -e "${BLUE}[4/5]${NC} Construyendo imágenes Docker..."

if docker images | grep -q "source.*latest" && docker images | grep -q "sink.*latest"; then
    echo -e "${GREEN}✓ Imágenes ya existen${NC}"
else
    echo "Construyendo source..."
    docker build -q -t source:latest ./source
    echo "Construyendo sink..."
    docker build -q -t sink:latest ./sink
    echo -e "${GREEN}✓ Imágenes construidas${NC}"
fi

# Paso 5: Aplicar RBAC
echo ""
echo -e "${BLUE}[5/5]${NC} Configurando permisos de Kubernetes..."
kubectl apply -f k8s/rbac.yaml > /dev/null 2>&1
echo -e "${GREEN}✓ Permisos configurados${NC}"

# Resumen
echo ""
echo "╔═══════════════════════════════════════════════════════════════╗"
echo "║                     ✅ TODO LISTO                             ║"
echo "╚═══════════════════════════════════════════════════════════════╝"
echo ""
echo -e "${GREEN}El proyecto está configurado y listo para usar.${NC}"
echo ""
echo "Próximos pasos:"
echo ""
echo -e "${YELLOW}1.${NC} Inicia el orchestrator:"
echo "   ${BLUE}make run-orchestrator${NC}"
echo "   o"
echo "   ${BLUE}./gradlew :orchestrator:run${NC}"
echo ""
echo -e "${YELLOW}2.${NC} En otra terminal, crea un job:"
echo "   ${BLUE}./test-orchestrator.sh${NC}"
echo "   o"
echo "   ${BLUE}make test${NC}"
echo ""
echo -e "${YELLOW}3.${NC} Ver la documentación:"
echo "   ${BLUE}cat START_HERE.md${NC}"
echo ""
echo "═══════════════════════════════════════════════════════════════"
echo ""

