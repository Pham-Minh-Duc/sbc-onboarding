# SBC OJT Blueprint & Starter Parent

This starter kit mirrors Security Bank (SBC) microservice conventions (such as CASA services) in a standalone setup that runs locally without internal corporate Maven/GitLab access.

## What Is Included

1. **`ojt-starter-parent/`**: Training equivalent of SBC's `bbx-starter-parent`. Centralizes Java 17, Spring Boot 3.5.x, Netflix DGS, NATS, MapStruct, Lombok, and OpenAPI dependency management.
2. **`bbx-ojt-blueprint.py`**: Interactive project generator mirroring SBC's `generator-jhipster-bbx-blueprint`. Generates a clean Spring WebFlux service skeleton with:
   - `com.sbc.bbx.blueprint` (cross-cutting `GlobalExceptionHandler` and `ApiErrorResponse`)
   - `com.sbc.bbx.<domain>` standard SBC package structure (`controllers/`, `datafetchers/`, `services/impl/`, `connectors/impl/`, `messaging/`, `repositories/`, `models/dto/{request,response}/`, `models/entity/`, `mappers/`, `exceptions/`, `configurations/`, `constants/`, `utilities/`)
   - Minimal skeleton classes with `// TODO` notes explaining each layer's responsibility
3. **`../../../docker-compose.yml`**: Local infrastructure (PostgreSQL, MongoDB, Redis, NATS, Kafka).

---

## Quick Start

### Step 1: Install the Parent POM into Local Maven (`~/.m2`)
```bash
cd ojt-starter-parent
mvn clean install
cd ..
```

### Step 2: Generate the 3 Microservices
You can run the blueprint interactively:
```bash
python3 bbx-ojt-blueprint.py
```

Or use CLI flags directly to scaffold all 3 services from the challenge:

```bash
# 1. API Service (Port 8081) - REST + GraphQL + MongoDB Read Model + NATS Client + Kafka Producer
python3 bbx-ojt-blueprint.py \
  --name api-service \
  --domain api \
  --port 8081 \
  --api rest,graphql \
  --messaging nats,kafka \
  --db mongodb \
  --output ./services/api-service

# 2. Data Service (Port 8082) - NATS Subscriber + PostgreSQL R2DBC + Liquibase + Redis
python3 bbx-ojt-blueprint.py \
  --name data-service \
  --domain data \
  --port 8082 \
  --api none \
  --messaging nats \
  --db r2dbc,redis \
  --liquibase \
  --output ./services/data-service

# 3. Notification Service (Port 8083) - Kafka Consumer + MongoDB Audit Logs
python3 bbx-ojt-blueprint.py \
  --name notification-service \
  --domain notification \
  --port 8083 \
  --api none \
  --messaging kafka \
  --db mongodb \
  --output ./services/notification-service
```

### Step 3: Start Local Infrastructure
```bash
docker compose up -d
```

### Step 4: Verify Compilation
```bash
cd services/api-service && mvn clean compile
cd ../data-service && mvn clean compile
cd ../notification-service && mvn clean compile
```

---

## SBC Architecture & Coding Rules to Follow

- **Controllers (`controllers/`)**: HTTP boundary only. Validate requests (`@Valid`), delegate to a `Service`, and return `Mono<ResponseEntity<...>>`. Never place business logic or repository calls in controllers.
- **GraphQL Resolvers (`datafetchers/`)**: Use Netflix DGS (`@DgsComponent`, `@DgsQuery`). Read directly from the MongoDB Read Model without calling `data-service` over NATS.
- **Services (`services/` & `services/impl/`)**: Own business logic, validations, duplicate/eligibility checks, and reactive orchestration (`Mono`/`Flux`). Never call `.block()`.
- **Connectors & Messaging (`connectors/impl/`, `messaging/`)**: Encapsulate NATS request-reply gateways (`data.customer.create`, `data.account.create`) and Kafka producers/consumers (`onboarding.events`, `account.events`).
- **DTO Naming (`models/dto/request|response/`)**: Use `*Request` and `*Response` suffixes (never `*DTO`). Keep each class in its own top-level `.java` file.
- **Configuration (`application.yml` & `configurations/`)**: Keep ports, NATS subjects, Kafka topics, and DB URIs in `application.yml` and bind them via `@ConfigurationProperties`. Never hardcode them in Java classes.
