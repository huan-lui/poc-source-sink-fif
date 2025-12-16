.PHONY: help build build-images run-orchestrator test setup-k8s clean deploy-k8s verify

.DEFAULT_GOAL := help

help: ## Muestra esta ayuda
	@echo "🚀 FIFO Orchestrator - Comandos disponibles"
	@echo ""
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | sort | awk 'BEGIN {FS = ":.*?## "}; {printf "\033[36m%-20s\033[0m %s\n", $$1, $$2}'
	@echo ""
	@echo "💡 Tip: Lee START_HERE.md para comenzar"

build: ## Compila todos los módulos
	./gradlew build

build-images: ## Construye las imágenes Docker
	docker build -t source:latest ./source
	docker build -t sink:latest ./sink
	docker build -t controller:latest ./controller
	docker build -t orchestrator:latest ./orchestrator

build-images-kind: ## Construye y carga imágenes en kind
	@echo "🔨 Construyendo imágenes..."
	./gradlew :source:build :sink:build :controller:build
	docker build -t source:latest ./source
	docker build -t sink:latest ./sink
	docker build -t controller:latest ./controller
	@echo "📦 Cargando imágenes en kind..."
	kind load docker-image source:latest --name fifo-cluster
	kind load docker-image sink:latest --name fifo-cluster
	kind load docker-image controller:latest --name fifo-cluster
	@echo "✅ Imágenes listas en kind"

run-orchestrator: ## Ejecuta el orchestrator localmente
	./gradlew :orchestrator:run

test: ## Ejecuta el script de testing
	./test-orchestrator.sh

setup-k8s: ## Configura el entorno local de Kubernetes
	./setup-local-k8s.sh

verify: ## Verifica que el setup está correcto
	./verify-setup.sh

deploy-k8s: ## Despliega el orchestrator en Kubernetes
	kubectl apply -f k8s/rbac.yaml
	kubectl apply -f k8s/orchestrator-deployment.yaml

clean: ## Limpia los builds y jobs de Kubernetes
	./gradlew clean
	kubectl delete jobs --field-selector status.successful=1 || true

load-images-kind: ## Carga las imágenes al cluster kind
	kind load docker-image source:latest --name fifo-cluster
	kind load docker-image sink:latest --name fifo-cluster
	kind load docker-image controller:latest --name fifo-cluster
	kind load docker-image orchestrator:latest --name fifo-cluster

port-forward: ## Port forward del orchestrator en K8s
	kubectl port-forward svc/orchestrator 8080:8080

