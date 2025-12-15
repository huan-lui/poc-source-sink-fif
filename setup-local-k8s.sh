#!/bin/bash

set -e

echo "🚀 Setup local Kubernetes environment for FIFO Orchestrator"
echo ""

# Función para verificar si un comando existe
command_exists() {
    command -v "$1" >/dev/null 2>&1
}

# Verificar Docker
if ! command_exists docker; then
    echo "❌ Docker no está instalado. Por favor instala Docker Desktop."
    exit 1
fi

echo "✅ Docker encontrado"

# Verificar kubectl
if ! command_exists kubectl; then
    echo "❌ kubectl no está instalado."
    echo "Instalando kubectl..."
    brew install kubectl
fi

echo "✅ kubectl encontrado"

# Verificar si Kubernetes está habilitado
if ! kubectl cluster-info &> /dev/null; then
    echo "⚠️  Kubernetes no está disponible."
    echo ""
    echo "Opciones:"
    echo "1. Habilitar Kubernetes en Docker Desktop (Recomendado)"
    echo "   - Abre Docker Desktop"
    echo "   - Ve a Settings → Kubernetes"
    echo "   - Marca 'Enable Kubernetes'"
    echo "   - Click 'Apply & Restart'"
    echo ""
    echo "2. Instalar kind (Kubernetes in Docker)"
    read -p "¿Quieres instalar kind? (y/n): " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        if ! command_exists kind; then
            echo "Instalando kind..."
            brew install kind
        fi
        echo "Creando cluster kind..."
        kind create cluster --name fifo-cluster --config - <<EOF
kind: Cluster
apiVersion: kind.x-k8s.io/v1alpha4
nodes:
- role: control-plane
  extraPortMappings:
  - containerPort: 8080
    hostPort: 8080
    protocol: TCP
EOF
        kubectl cluster-info --context kind-fifo-cluster
    else
        echo "Por favor habilita Kubernetes y ejecuta este script nuevamente."
        exit 1
    fi
else
    echo "✅ Kubernetes cluster disponible"
    kubectl cluster-info
fi

echo ""
echo "📦 Construyendo imágenes Docker..."

# Build source
echo "Building source..."
cd source
docker build -t source:latest .
cd ..

# Build sink
echo "Building sink..."
cd sink
docker build -t sink:latest .
cd ..

# Build orchestrator
echo "Building orchestrator..."
cd orchestrator
../gradlew build
docker build -t orchestrator:latest .
cd ..

# Si estamos usando kind, cargar las imágenes
CURRENT_CONTEXT=$(kubectl config current-context)
if [[ $CURRENT_CONTEXT == kind-* ]]; then
    echo ""
    echo "📤 Cargando imágenes a kind cluster..."
    kind load docker-image source:latest --name fifo-cluster
    kind load docker-image sink:latest --name fifo-cluster
    kind load docker-image orchestrator:latest --name fifo-cluster
fi

echo ""
echo "🔐 Aplicando RBAC..."
kubectl apply -f k8s/rbac.yaml

echo ""
echo "✅ Setup completado!"
echo ""
echo "Para ejecutar el orchestrator localmente (fuera de K8s):"
echo "  cd orchestrator"
echo "  ../gradlew run"
echo ""
echo "Para desplegar el orchestrator en Kubernetes:"
echo "  kubectl apply -f k8s/orchestrator-deployment.yaml"
echo ""
echo "Para probar la creación de un job:"
echo "  curl -X POST http://localhost:8080/api/jobs/create \\"
echo "    -H 'Content-Type: application/json' \\"
echo "    -d '{\"namespace\": \"default\", \"sourceImage\": \"source:latest\", \"sinkImage\": \"sink:latest\"}'"
echo ""

