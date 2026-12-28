.DEFAULT_GOAL := help
.PHONY: help up down restart dev status logs test test-java test-web coverage api-types build storybook sync-url reset \
        server-up server-down server-status server-logs server-boot

# Use the project's Java when SDKMAN has it, otherwise whatever is on the PATH
JAVA_25 := $(HOME)/.sdkman/candidates/java/$(shell sed -n 's/^java=//p' .sdkmanrc)
ifneq ($(wildcard $(JAVA_25)),)
export JAVA_HOME := $(JAVA_25)
endif

# The database tests start Postgres through this socket
PODMAN_SOCKET := /run/user/$(shell id -u)/podman/podman.sock
ifneq ($(wildcard $(PODMAN_SOCKET)),)
export DOCKER_HOST ?= unix://$(PODMAN_SOCKET)
endif

help: ## Show this list
	@awk -F ':.*## ' '/^[a-z-]+:.*## / { printf "  make %-14s %s\n", $$1, $$2 }' $(MAKEFILE_LIST)

up: ## Start everything in the background
	@./scripts/up.sh

down: ## Stop everything, keeping accounts and watchlists
	@./scripts/stop.sh
	@podman-compose down

restart: ## Rebuild and restart, picking up changes to code or .env
	@./scripts/stop.sh
	@./scripts/up.sh

dev: ## Start everything in this terminal, Ctrl+C to stop
	@./scripts/dev.sh

status: ## Show what is running
	@./scripts/status.sh

logs: ## Follow the logs, or one with: make logs s=gateway
	@tail -n 40 -F logs/$(or $(s),*).log

test: ## Run all tests, Java and web at the same time
	@$(MAKE) --no-print-directory -j2 --output-sync=target test-java test-web

# Stops at the test phase: packaging would replace the jars of a running app
test-java: ## Run the Java tests
	mvn -q -T 4 test
	@echo "Java tests passed"

test-web: web/node_modules api-types ## Type check and test the frontend
	npm --prefix web run typecheck
	npm --prefix web test

coverage: web/node_modules ## Run all tests and say where to find the coverage reports
	@$(MAKE) --no-print-directory -j2 --output-sync=target test-java coverage-web
	@ls */target/site/jacoco/index.html web/coverage/index.html

.PHONY: coverage-web
coverage-web:
	npm --prefix web run coverage

API_TYPES := $(patsubst api/%.yaml,web/src/api/generated/%.d.ts,$(wildcard api/*.yaml))
api-types: $(API_TYPES) ## Generate the frontend's types from the contracts in api/

# Through npx rather than package.json: it needs an older TypeScript than the app uses
web/src/api/generated/%.d.ts: api/%.yaml
	npx --yes -p typescript@5.9.3 -p openapi-typescript@7.13.0 -- openapi-typescript $< -o $@

build: web/node_modules api-types ## Build the jars and the frontend
	mvn -q -T 4 -DskipTests package
	npm --prefix web run build

storybook: web/node_modules ## Browse the components on port 6006
	npm --prefix web run storybook

sync-url: ## Tell Keycloak about a changed VOLTAN_PUBLIC_URL (up does this too)
	@./scripts/sync-keycloak-url.sh

reset: ## Delete all accounts and watchlists and start afresh
	@printf 'This deletes every Voltan account and watchlist. Type "yes" to continue: '; \
	read answer; [ "$$answer" = yes ] || { echo "Nothing was deleted"; exit 1; }
	@./scripts/stop.sh
	@podman-compose down -v

server-up: ## On the server: build and start everything in containers, also to update
	@./scripts/server.sh up

server-down: ## On the server: stop, keeping accounts and watchlists
	@./scripts/server.sh down

server-status: ## On the server: show the containers
	@./scripts/server.sh status

server-logs: ## On the server: follow the logs, or one with s=gateway
	@./scripts/server.sh logs $(s)

server-boot: ## On the server: start Voltan whenever the machine starts
	@./scripts/server.sh boot

web/node_modules: web/package-lock.json
	npm --prefix web ci
	@touch $@
