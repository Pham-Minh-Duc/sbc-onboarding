#!/usr/bin/env python3
"""
SBC OJT Blueprint Generator
Mirrors SBC's generator-jhipster-bbx-blueprint workflow in pure Python 3.
Generates a clean Spring WebFlux microservice skeleton inheriting from ojt-starter-parent.
"""

import argparse
from pathlib import Path
import re
import sys


def to_pascal_case(name: str) -> str:
    parts = re.split(r"[^a-zA-Z0-9]+", name.strip())
    return "".join(p[:1].upper() + p[1:] for p in parts if p)


def sanitize_domain(name: str) -> str:
    cleaned = re.sub(r"[^a-zA-Z0-9]", "", name.lower())
    return cleaned or "service"


def prompt_text(label: str, default: str) -> str:
    value = input(f"{label} [{default}]: ").strip()
    return value if value else default


def prompt_multi(label: str, valid_options: list[str], default: str) -> set[str]:
    opts_display = "/".join(valid_options)
    while True:
        raw = input(f"{label} ({opts_display}, comma-separated) [{default}]: ").strip().lower()
        chosen = raw if raw else default.lower()
        items = {item.strip() for item in chosen.split(",") if item.strip()}
        if "none" in items and len(items) == 1:
            return set()
        if items and items.issubset(set(valid_options)):
            items.discard("none")
            return items
        print(f"  Invalid selection. Allowed values: {', '.join(valid_options)}")


def prompt_bool(label: str, default: bool) -> bool:
    hint = "Y/n" if default else "y/N"
    raw = input(f"{label} [{hint}]: ").strip().lower()
    if not raw:
        return default
    return raw in {"y", "yes", "true", "1"}


def parse_csv_set(raw: str, valid_options: set[str]) -> set[str]:
    items = {item.strip().lower() for item in raw.split(",") if item.strip()}
    if not items or items == {"none"}:
        return set()
    invalid = items - valid_options
    if invalid:
        raise ValueError(f"Invalid option(s): {', '.join(sorted(invalid))}")
    items.discard("none")
    return items


def build_pom(service_name: str, api: set[str], messaging: set[str], db: set[str], liquibase: bool) -> str:
    deps = [
        """        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webflux</artifactId>
        </dependency>""",
        """        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>""",
        """        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>""",
        """        <dependency>
            <groupId>org.mapstruct</groupId>
            <artifactId>mapstruct</artifactId>
        </dependency>""",
    ]

    if "rest" in api:
        deps.append("""        <dependency>
            <groupId>org.springdoc</groupId>
            <artifactId>springdoc-openapi-starter-webflux-ui</artifactId>
        </dependency>""")

    if "graphql" in api:
        deps.append("""        <dependency>
            <groupId>com.netflix.graphql.dgs</groupId>
            <artifactId>graphql-dgs-spring-graphql-starter</artifactId>
        </dependency>""")

    if "nats" in messaging:
        deps.append("""        <dependency>
            <groupId>io.nats</groupId>
            <artifactId>jnats</artifactId>
        </dependency>""")

    if "kafka" in messaging:
        deps.append("""        <dependency>
            <groupId>org.springframework.kafka</groupId>
            <artifactId>spring-kafka</artifactId>
        </dependency>""")

    if "mongodb" in db:
        deps.append("""        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-mongodb-reactive</artifactId>
        </dependency>""")

    if "r2dbc" in db:
        deps.append("""        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-r2dbc</artifactId>
        </dependency>""")
        deps.append("""        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>r2dbc-postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>""")

    if liquibase:
        deps.append("""        <dependency>
            <groupId>org.liquibase</groupId>
            <artifactId>liquibase-core</artifactId>
        </dependency>""")
        deps.append("""        <dependency>
            <groupId>org.springframework</groupId>
            <artifactId>spring-jdbc</artifactId>
        </dependency>""")
        deps.append("""        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>""")

    if "redis" in db:
        deps.append("""        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis-reactive</artifactId>
        </dependency>""")

    deps.extend([
        """        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>""",
        """        <dependency>
            <groupId>io.projectreactor</groupId>
            <artifactId>reactor-test</artifactId>
            <scope>test</scope>
        </dependency>""",
    ])

    joined_deps = "\n\n".join(deps)
    return f"""<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.sbc.bbx</groupId>
        <artifactId>ojt-starter-parent</artifactId>
        <version>1.0.0</version>
        <relativePath/>
    </parent>

    <artifactId>{service_name}</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>{service_name}</name>
    <description>SBC OJT microservice generated from bbx-ojt-blueprint</description>

    <dependencies>
{joined_deps}
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
"""


def build_application_yml(
    service_name: str,
    domain: str,
    port: int,
    api: set[str],
    messaging: set[str],
    db: set[str],
    liquibase: bool,
) -> str:
    lines = [
        "server:",
        f"  port: {port}",
        "",
        "spring:",
        "  application:",
        f"    name: {service_name}",
    ]

    if "mongodb" in db or "r2dbc" in db or "redis" in db:
        lines.append("  data:")
        if "mongodb" in db:
            lines.extend([
                "    mongodb:",
                "      uri: mongodb://localhost:27017/onboarding_read_db",
            ])
        if "redis" in db:
            lines.extend([
                "    redis:",
                "      host: localhost",
                "      port: 6379",
            ])

    if "r2dbc" in db:
        lines.extend([
            "  r2dbc:",
            "    url: r2dbc:postgresql://localhost:5432/onboarding_db",
            "    username: postgres",
            "    password: postgres",
        ])

    if liquibase:
        lines.extend([
            "  liquibase:",
            "    enabled: true",
            "    change-log: classpath:db/changelog/db.changelog-master.yaml",
            "    url: jdbc:postgresql://localhost:5432/onboarding_db",
            "    user: postgres",
            "    password: postgres",
        ])

    if "kafka" in messaging:
        lines.extend([
            "  kafka:",
            "    bootstrap-servers: localhost:9092",
            "    consumer:",
            f"      group-id: {service_name}-group",
            "      auto-offset-reset: earliest",
            "      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer",
            "      value-deserializer: org.apache.kafka.common.serialization.StringDeserializer",
            "    producer:",
            "      key-serializer: org.apache.kafka.common.serialization.StringSerializer",
            "      value-serializer: org.apache.kafka.common.serialization.StringSerializer",
        ])

    if "graphql" in api:
        lines.extend([
            "",
            "dgs:",
            "  graphql:",
            "    path: /graphql",
            "    graphiql:",
            "      enabled: true",
        ])

    if "nats" in messaging:
        lines.extend([
            "",
            "nats:",
            "  url: nats://localhost:4222",
            "  timeout-ms: 5000",
            "  subjects:",
            "    customer-create: data.customer.create",
            "    account-create: data.account.create",
        ])

    lines.extend([
        "",
        f"{domain}:",
        "  config:",
        "    # TODO: Add domain-specific configuration properties here and bind via @ConfigurationProperties",
        "    enabled: true",
        "",
    ])
    return "\n".join(lines)


def write_text(path: Path, content: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8")


def generate_service(
    output_dir: Path,
    service_name: str,
    domain: str,
    port: int,
    api: set[str],
    messaging: set[str],
    db: set[str],
    liquibase: bool,
) -> None:
    base_pkg = "com.sbc.bbx"
    domain_pkg = f"{base_pkg}.{domain}"
    app_class = f"{to_pascal_case(service_name)}Application"

    java_root = output_dir / "src" / "main" / "java"
    test_root = output_dir / "src" / "test" / "java"
    res_root = output_dir / "src" / "main" / "resources"

    base_path = java_root / "com" / "sbc" / "bbx"
    blueprint_path = base_path / "blueprint"
    domain_path = base_path / domain

    write_text(output_dir / "pom.xml", build_pom(service_name, api, messaging, db, liquibase))
    write_text(
        res_root / "application.yml",
        build_application_yml(service_name, domain, port, api, messaging, db, liquibase),
    )

    # Main Application class
    write_text(
        base_path / f"{app_class}.java",
        f"""package {base_pkg};

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class {app_class} {{

    public static void main(String[] args) {{
        SpringApplication.run({app_class}.class, args);
    }}
}}
""",
    )

    # Blueprint cross-cutting error handling (mirrors SBC's com.sbc.bbx.blueprint package)
    write_text(
        blueprint_path / "models" / "ApiErrorResponse.java",
        f"""package {base_pkg}.blueprint.models;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Standard error response envelope shared across SBC services.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiErrorResponse {{

    private String code;
    private String message;
    private Instant timestamp;
}}
""",
    )

    write_text(
        blueprint_path / "exceptions" / "GlobalExceptionHandler.java",
        f"""package {base_pkg}.blueprint.exceptions;

import {base_pkg}.blueprint.models.ApiErrorResponse;
import {domain_pkg}.exceptions.BusinessException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import reactor.core.publisher.Mono;

/**
 * Cross-cutting exception handler mirroring SBC blueprint error handling.
 * TODO: Add handlers for specific domain exceptions (e.g. 409 Conflict, 422 Unprocessable Entity).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {{

    @ExceptionHandler(BusinessException.class)
    public Mono<ResponseEntity<ApiErrorResponse>> handleBusinessException(BusinessException ex) {{
        ApiErrorResponse body = ApiErrorResponse.builder()
                .code(ex.getErrorCode())
                .message(ex.getMessage())
                .timestamp(Instant.now())
                .build();
        return Mono.just(ResponseEntity.status(ex.getStatus()).body(body));
    }}

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ApiErrorResponse>> handleValidationException(WebExchangeBindException ex) {{
        ApiErrorResponse body = ApiErrorResponse.builder()
                .code("VALIDATION_ERROR")
                .message(ex.getMessage())
                .timestamp(Instant.now())
                .build();
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body));
    }}
}}
""",
    )

    # Domain constants, exceptions, configuration properties, utilities
    write_text(
        domain_path / "constants" / "AppConstants.java",
        f"""package {domain_pkg}.constants;

/**
 * TODO: Define domain constants, NATS subject keys, Kafka topic names, and status codes here.
 * Avoid scattering magic strings or magic numbers across services.
 */
public final class AppConstants {{

    private AppConstants() {{
    }}
}}
""",
    )

    write_text(
        domain_path / "exceptions" / "BusinessException.java",
        f"""package {domain_pkg}.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * TODO: Create dedicated semantic exception subclasses per error case
 * (e.g. DuplicateCustomerException -> 409, IneligibleAccountException -> 422).
 */
@Getter
public class BusinessException extends RuntimeException {{

    private final String errorCode;
    private final HttpStatus status;

    public BusinessException(String errorCode, String message, HttpStatus status) {{
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }}
}}
""",
    )

    write_text(
        domain_path / "configurations" / "AppProperties.java",
        f"""package {domain_pkg}.configurations;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * TODO: Bind custom properties from application.yml here.
 * SBC rule: Zero hardcoded defaults in Java; define configuration values in application.yml.
 */
@Data
@ConfigurationProperties(prefix = "{domain}.config")
public class AppProperties {{

    private boolean enabled;
}}
""",
    )

    write_text(
        domain_path / "utilities" / "ValidationUtil.java",
        f"""package {domain_pkg}.utilities;

/**
 * TODO: Place stateless helper methods here (SBC naming convention uses 'utilities', not 'utils').
 */
public final class ValidationUtil {{

    private ValidationUtil() {{
    }}
}}
""",
    )

    # DTOs & Mapper
    write_text(
        domain_path / "models" / "dto" / "request" / "SampleRequest.java",
        f"""package {domain_pkg}.models.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * TODO: Replace or add *Request classes (SBC naming uses *Request, never *RequestDTO).
 * Keep each DTO in its own top-level file (no static inner classes).
 */
@Data
public class SampleRequest {{

    @NotBlank(message = "id must not be blank")
    private String id;
}}
""",
    )

    write_text(
        domain_path / "models" / "dto" / "response" / "SampleResponse.java",
        f"""package {domain_pkg}.models.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * TODO: Replace or add *Response classes (SBC naming uses *Response, *Item, *View).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleResponse {{

    private String id;
    private String status;
}}
""",
    )

    write_text(
        domain_path / "mappers" / "SampleMapper.java",
        f"""package {domain_pkg}.mappers;

import org.mapstruct.Mapper;

/**
 * TODO: Define MapStruct mapping methods between entities/documents and DTOs.
 */
@Mapper(componentModel = "spring")
public interface SampleMapper {{
}}
""",
    )

    # Service Layer
    write_text(
        domain_path / "services" / "SampleService.java",
        f"""package {domain_pkg}.services;

import {domain_pkg}.models.dto.request.SampleRequest;
import {domain_pkg}.models.dto.response.SampleResponse;
import reactor.core.publisher.Mono;

/**
 * TODO: Define reactive service contracts returning Mono<T> or Flux<T>.
 */
public interface SampleService {{

    Mono<SampleResponse> process(SampleRequest request);
}}
""",
    )

    write_text(
        domain_path / "services" / "impl" / "SampleServiceImpl.java",
        f"""package {domain_pkg}.services.impl;

import {domain_pkg}.models.dto.request.SampleRequest;
import {domain_pkg}.models.dto.response.SampleResponse;
import {domain_pkg}.services.SampleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * TODO: Implement business logic, domain validations, and reactive orchestration here.
 * SBC rules:
 * - Never call .block() inside a reactive pipeline.
 * - Avoid nested flatMap blocks; extract small helper methods and use method references.
 */
@Service
@RequiredArgsConstructor
public class SampleServiceImpl implements SampleService {{

    @Override
    public Mono<SampleResponse> process(SampleRequest request) {{
        // TODO: Implement step-by-step flow according to the sequence diagram.
        return Mono.error(new UnsupportedOperationException("TODO: implement service business logic"));
    }}
}}
""",
    )

    # REST Controller
    if "rest" in api:
        write_text(
            domain_path / "controllers" / "SampleController.java",
            f"""package {domain_pkg}.controllers;

import {domain_pkg}.models.dto.request.SampleRequest;
import {domain_pkg}.models.dto.response.SampleResponse;
import {domain_pkg}.services.SampleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * TODO: HTTP boundary only — validate input with @Valid, delegate to Service, and map HTTP status.
 * Do NOT put business logic or repository calls in Controllers.
 */
@RestController
@RequestMapping("/api/v1/samples")
@RequiredArgsConstructor
public class SampleController {{

    private final SampleService sampleService;

    @PostMapping
    public Mono<ResponseEntity<SampleResponse>> handleRequest(@Valid @RequestBody SampleRequest request) {{
        // TODO: Rename endpoints and DTOs per challenge spec (e.g., POST /customers, POST /accounts).
        return sampleService.process(request)
                .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }}
}}
""",
        )

    # GraphQL DataFetcher (Netflix DGS)
    if "graphql" in api:
        write_text(
            domain_path / "datafetchers" / "SampleDataFetcher.java",
            f"""package {domain_pkg}.datafetchers;

import com.netflix.graphql.dgs.DgsComponent;
import com.netflix.graphql.dgs.DgsQuery;
import com.netflix.graphql.dgs.InputArgument;
import reactor.core.publisher.Mono;

/**
 * TODO: Implement Netflix DGS GraphQL resolvers here.
 * Fast-read pattern: query the MongoDB Read Model directly without calling Data Service over NATS.
 */
@DgsComponent
public class SampleDataFetcher {{

    @DgsQuery
    public Mono<String> health(@InputArgument String id) {{
        // TODO: Replace with customer(id: ID!) query returning customer profile and accounts from MongoDB.
        return Mono.just("OK");
    }}
}}
""",
        )

        write_text(
            res_root / "graphql" / "schema.graphqls",
            """# TODO: Define Customer and Account GraphQL types and queries according to Task 3.
type Query {
    health(id: String): String
}
""",
        )

    # NATS Connector / Subscriber
    if "nats" in messaging:
        write_text(
            domain_path / "configurations" / "NatsConfig.java",
            f"""package {domain_pkg}.configurations;

import io.nats.client.Connection;
import io.nats.client.Nats;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * TODO: Manage NATS client connection lifecycle cleanly.
 */
@Configuration
public class NatsConfig {{

    @Bean(destroyMethod = "close")
    public Connection natsConnection(@Value("${{nats.url}}") String natsUrl)
            throws IOException, InterruptedException {{
        return Nats.connect(natsUrl);
    }}
}}
""",
        )

        write_text(
            domain_path / "connectors" / "SampleNatsGateway.java",
            f"""package {domain_pkg}.connectors;

import reactor.core.publisher.Mono;

/**
 * TODO: Outbound NATS Request-Reply gateway contract (or inbound dispatcher contract).
 */
public interface SampleNatsGateway {{

    Mono<String> sendRequest(String subject, String payload);
}}
""",
        )

        write_text(
            domain_path / "connectors" / "impl" / "SampleNatsGatewayImpl.java",
            f"""package {domain_pkg}.connectors.impl;

import {domain_pkg}.connectors.SampleNatsGateway;
import io.nats.client.Connection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * TODO: Implement NATS Request-Reply messaging (API Service -> Data Service)
 * or NATS Dispatcher subscription (Data Service listening on data.customer.create / data.account.create).
 */
@Component
@RequiredArgsConstructor
public class SampleNatsGatewayImpl implements SampleNatsGateway {{

    private final Connection natsConnection;

    @Override
    public Mono<String> sendRequest(String subject, String payload) {{
        // TODO: Serialize JSON payload, send NATS request with timeout, and deserialize reply without blocking Netty event loop.
        return Mono.error(new UnsupportedOperationException("TODO: implement NATS gateway"));
    }}
}}
""",
        )

    # Kafka Producer / Consumer
    if "kafka" in messaging:
        write_text(
            domain_path / "messaging" / "SampleKafkaMessaging.java",
            f"""package {domain_pkg}.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * TODO: Implement Kafka event publishing (API Service: CUSTOMER_CREATED / ACCOUNT_OPENED)
 * or @KafkaListener event consumption (Notification Service).
 */
@Component
@RequiredArgsConstructor
public class SampleKafkaMessaging {{

    private final KafkaTemplate<String, String> kafkaTemplate;

    public void publishEvent(String topic, String key, String payload) {{
        // TODO: Publish domain event asynchronously and handle completion/errors cleanly.
        throw new UnsupportedOperationException("TODO: implement Kafka messaging");
    }}
}}
""",
        )

    # MongoDB Document & Reactive Repository
    if "mongodb" in db:
        write_text(
            domain_path / "models" / "entity" / "SampleDocument.java",
            f"""package {domain_pkg}.models.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * TODO: Model MongoDB Read Model (customer_profile) or notification audit log document.
 */
@Data
@Document(collection = "sample_collection")
public class SampleDocument {{

    @Id
    private String id;
}}
""",
        )

        write_text(
            domain_path / "repositories" / "SampleMongoRepository.java",
            f"""package {domain_pkg}.repositories;

import {domain_pkg}.models.entity.SampleDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

/**
 * TODO: Add reactive MongoDB query methods (e.g. existsByEmailOrMobile).
 */
public interface SampleMongoRepository extends ReactiveMongoRepository<SampleDocument, String> {{
}}
""",
        )

    # PostgreSQL R2DBC Entity & Repository
    if "r2dbc" in db:
        write_text(
            domain_path / "models" / "entity" / "SampleEntity.java",
            f"""package {domain_pkg}.models.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/**
 * TODO: Define R2DBC entities mapped to PostgreSQL tables (customer, account, transaction_log).
 */
@Data
@Table("sample_table")
public class SampleEntity {{

    @Id
    private String id;
}}
""",
        )

        write_text(
            domain_path / "repositories" / "SampleR2dbcRepository.java",
            f"""package {domain_pkg}.repositories;

import {domain_pkg}.models.entity.SampleEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

/**
 * TODO: Define reactive SQL queries via R2DBC.
 */
public interface SampleR2dbcRepository extends ReactiveCrudRepository<SampleEntity, String> {{
}}
""",
        )

    # Liquibase master changelog
    if liquibase:
        write_text(
            res_root / "db" / "changelog" / "db.changelog-master.yaml",
            """databaseChangeLog:
  # TODO: Add Liquibase changesets to create PostgreSQL tables:
  # - customer (id, email, mobile, full_name, created_at)
  # - account (id, customer_id, account_num, type, balance)
  # - transaction_log (id, account_id, action, created_at)
""",
        )

    # Redis Config
    if "redis" in db:
        write_text(
            domain_path / "configurations" / "RedisConfig.java",
            f"""package {domain_pkg}.configurations;

import org.springframework.context.annotation.Configuration;

/**
 * TODO: Configure ReactiveRedisTemplate / cache TTL settings for Data Service.
 */
@Configuration
public class RedisConfig {{
}}
""",
        )

    # Basic context-load test placeholder
    write_text(
        test_root / "com" / "sbc" / "bbx" / f"{app_class}Tests.java",
        f"""package {base_pkg};

import org.junit.jupiter.api.Test;

class {app_class}Tests {{

    @Test
    void placeholder() {{
        // TODO: Add StepVerifier / WebTestClient / unit tests once business logic is implemented.
    }}
}}
""",
    )


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="SBC OJT Blueprint Generator (mirrors generator-jhipster-bbx-blueprint)"
    )
    parser.add_argument("--name", help="Service name / Maven artifactId (e.g. api-service)")
    parser.add_argument("--domain", help="Package domain suffix under com.sbc.bbx (e.g. api)")
    parser.add_argument("--port", type=int, help="Server HTTP port (e.g. 8081)")
    parser.add_argument("--api", help="Comma-separated API methods: rest, graphql, none")
    parser.add_argument("--messaging", help="Comma-separated brokers: nats, kafka, none")
    parser.add_argument("--db", help="Comma-separated datastores: mongodb, r2dbc, redis, none")
    parser.add_argument("--liquibase", action="store_true", help="Enable Liquibase SQL migrations")
    parser.add_argument("--output", help="Target output directory (default: ./services/<name>)")
    return parser.parse_args()


def main() -> int:
    args = parse_args()

    if args.name:
        service_name = args.name.strip()
        domain = sanitize_domain(args.domain or service_name.replace("-service", ""))
        port = args.port or 8081
        api = parse_csv_set(args.api or "rest", {"rest", "graphql", "none"})
        messaging = parse_csv_set(args.messaging or "none", {"nats", "kafka", "none"})
        db = parse_csv_set(args.db or "none", {"mongodb", "r2dbc", "redis", "none"})
        liquibase = bool(args.liquibase)
        output_dir = Path(args.output or f"./services/{service_name}")
    else:
        print("=== SBC OJT Microservice Blueprint Generator ===")
        service_name = prompt_text("1. Service name (artifactId)", "api-service")
        default_domain = sanitize_domain(service_name.replace("-service", ""))
        domain = sanitize_domain(prompt_text("2. Domain package suffix (com.sbc.bbx.<domain>)", default_domain))
        port = int(prompt_text("3. Server port", "8081"))
        api = prompt_multi("4. API publish methods", ["rest", "graphql", "none"], "rest")
        messaging = prompt_multi("5. Message brokers", ["nats", "kafka", "none"], "none")
        db = prompt_multi("6. Datastores", ["mongodb", "r2dbc", "redis", "none"], "mongodb")
        liquibase = prompt_bool("7. Enable Liquibase migrations?", "r2dbc" in db)
        output_dir = Path(prompt_text("8. Output directory", f"./services/{service_name}"))

    generate_service(
        output_dir=output_dir.resolve(),
        service_name=service_name,
        domain=domain,
        port=port,
        api=api,
        messaging=messaging,
        db=db,
        liquibase=liquibase,
    )

    print(f"\nGenerated SBC OJT service '{service_name}' at: {output_dir.resolve()}")
    print("Next step: cd into the service folder and run `mvn clean compile`.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
