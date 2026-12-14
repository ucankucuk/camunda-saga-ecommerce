# Shortcuts for local development. Run `make help` to list them.
COMPOSE := docker compose --project-directory infra/docker-compose -f infra/docker-compose/compose.yaml
MVNW := ./mvnw

.DEFAULT_GOAL := help

.PHONY: help
help: ## Show this help
	@grep -E '^[a-zA-Z_-]+:.*?## ' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-18s\033[0m %s\n", $$1, $$2}'

.PHONY: build
build: ## Build all modules and run all checks and tests
	$(MVNW) verify

.PHONY: format
format: ## Format the code with Spotless
	$(MVNW) spotless:apply

.PHONY: infra-up
infra-up: ## Start Camunda, PostgreSQL, Kafka and Kafka UI
	$(COMPOSE) up -d --wait

.PHONY: infra-down
infra-down: ## Stop the infrastructure (keeps data)
	$(COMPOSE) down

.PHONY: infra-reset
infra-reset: ## Stop the infrastructure and delete all data volumes
	$(COMPOSE) down -v

.PHONY: infra-ps
infra-ps: ## Show the state of the infrastructure containers
	$(COMPOSE) ps

.PHONY: infra-logs
infra-logs: ## Follow the infrastructure logs
	$(COMPOSE) logs -f

SERVICES := api-gateway order-service inventory-service payment-service shipping-service notification-service customer-service catalog-service

.PHONY: $(addprefix run-,$(SERVICES))
$(addprefix run-,$(SERVICES)): run-%:
	$(MVNW) -q install -DskipTests -pl libs/architecture-rules -am
	cd services/$* && ../../mvnw spring-boot:run

.PHONY: run-help
run-help: ## Run a single service: make run-<service>, e.g. make run-order-service
	@echo "Services: $(SERVICES)"
