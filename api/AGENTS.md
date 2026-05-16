# AGENTS.md — App API (template)

Project-specific guide for AI agents working in this repository. Read before making any change.

> Reusable generic rules (Clean Arch + DDD + Quarkus) live in `.claude/rules/`. This file documents only what is **specific** to this project. When starting a new project from this template, replace the contents below to reflect your domain while keeping the pointers to `.claude/rules/` intact.

---

## 1. Project overview

Minimal Quarkus backend template using **Clean Architecture + DDD** and a custom **Mediator** pipeline. Comes pre-wired with PostgreSQL + Flyway, Kafka, Mailer and AWS S3 dependencies (configured but unused — add your own gateways).

- **Stack**: Java 25, Quarkus 3.35.1, PostgreSQL 16, Flyway, Hibernate ORM (`quarkus-spring-data-jpa`), SmallRye Reactive Messaging (Kafka), Quarkus Mailer, AWS S3, Auth0 java-jwt, BCrypt, Lombok, ModelMapper, Gson.
- **Tests**: JUnit 5, RestAssured, Mockito (`@InjectMock`), AssertJ, Testcontainers (Postgres) and SmallRye in-memory connector for Kafka.
- **Build**: Maven Wrapper (`./mvnw`).
- **Runtime**: container Java 25 (Eclipse Temurin Alpine). Port `8081`. Base path `/api/v1`.

---

## 2. Package structure

Root package: `com.example.app` (rename when starting a new project).

```
core/                          # Domain core (no transport framework deps)
  annotation/                  # Custom annotations (e.g. @ObjectFieldsOnly)
  domain/
    entity/      + base/       # JPA entities (BaseEntity with createdAt/updatedAt)
    enums/       + base/       # Enums + IEnum/IEnumConverter (generic AttributeConverter)
    factory/                   # Aggregate factories
    service/                   # Domain services (validators, domain rule orchestration)
    usecase/<bounded-context>/ # Use cases (suffix "UC") — start with ping/
  dto/                         # Core DTOs
    base/                      # BaseDTO (Serializable)
    record/                    # Immutable DTOs (Java records) for simple inputs/outputs
  event/                       # Domain event publication
  exception/                   # BusinessException, ValidatorException, ...
  gateway/<category>/          # Gateway interfaces (suffix "GTW") — outbound ports
  mediator/      + command/    # Mediator (Command/CommandHandler/AsyncCommandHandler)
  repository/                  # Spring Data JPA repositories (interfaces)
  util/                        # Pure helpers (StringUtil, DateUtil, ...)

inbound/                       # Entry points (controllers/listeners). Only call UCs.
  http/                        # JAX-RS Controllers (suffix "Controller") — start with PingController
  event/                       # Kafka listeners (suffix "KafkaListener")

infra/                         # Gateway implementations and framework details
  config/                      # CDI producers / config (e.g. JacksonConfig)
  constants/                   # Infra constants (PrefixPathConstant)
  context/                     # @RequestScoped beans (auth context, correlation id)
  dto/         + mapper/       # Transport-specific DTOs + mappers
  exception/   + classes/handlers/  # JAX-RS ExceptionMappers + ErrorResponse
  interceptor/                 # JAX-RS filters
  mediator/    + handler/      # MediatorImpl + concrete handlers (suffix "CommandHandler")
  service/<category>/          # GTW implementations (suffix "Service")
```

Suffix conventions (follow when adding files):

| Suffix            | Layer      | Example                                  |
| ----------------- | ---------- | ---------------------------------------- |
| `*Entity`         | core       | `UserEntity`                             |
| `*Repository`     | core       | `UserRepository extends JpaRepository`   |
| `*UC`             | core       | `RegisterUC`                             |
| `*Factory`        | core       | `UserFactory`                            |
| `*Service` (core) | core       | `UserValidatorService` (domain service)  |
| `*GTW`            | core       | `AuthorizationGTW` (interface — port)    |
| `*Command`        | core       | `RegisterUserCommand` (record)           |
| `Enum*`           | core       | `EnumDocumentType`                       |
| `*DTO`            | core/infra | `UserDTO`                                |
| `*Record`         | core       | `PingRecord` (immutable input/output)    |
| `*Controller`     | inbound    | `PingController`                         |
| `*KafkaListener`  | inbound    | `OrderCreatedKafkaListener`              |
| `*CommandHandler` | infra      | `AuthenticateCommandHandler`             |
| `*Service`(infra) | infra      | `AuthorizationService implements *GTW`   |
| `*Mapper`         | infra      | `UserDtoMapper`                          |

Dependency direction: `inbound` → `core` ← `infra`. **`core` never imports `infra` or `inbound`.**

---

## 3. Built-in example

A single demo endpoint exercises the layered pattern end-to-end:

- `inbound/http/PingController.java` — JAX-RS controller, only delegates to UC.
- `core/domain/usecase/ping/PingUC.java` — use case (single `execute()` method).
- `core/dto/record/PingRecord.java` — immutable response record.

Hit `GET /api/v1/ping` to confirm the stack is wired correctly.

---

## 4. Useful commands

```bash
# Dev
./mvnw quarkus:dev                  # hot reload, port 8081

# Build
./mvnw clean package                # with tests
./mvnw clean package -DskipTests    # without tests (Dockerfile uses this)

# Tests
./mvnw test                                          # all
./mvnw test -Dtest=PingIntegrationTest               # single class
./mvnw test -Dtest=PingIntegrationTest#shouldRespondWithPong
```

> Integration tests boot a real Postgres via Testcontainers (`PostgresTestResource`). Docker must be running.

---

## 5. How to add a new use case (checklist)

1. **Entity/migration** — if schema changes, create `V<N+1>__*.sql` in `src/main/resources/db/migration` and add/update the `*Entity` in `core/domain/entity`.
2. **Repository** — interface `extends JpaRepository<E, UUID>` in `core/repository`.
3. **Domain service / factory** — invariants go to `core/domain/service` or `core/domain/factory`. Validations failing with `ValidatorException`.
4. **DTO/Record** — input/output in `core/dto` (POJO) or `core/dto/record` (record).
5. **Gateway (if external I/O needed)** — interface in `core/gateway/<cat>` + impl in `infra/service/<cat>`.
6. **UseCase** — `*UC` in `core/domain/usecase/<context>/`. `@ApplicationScoped` + `@Transactional` + `@RequiredArgsConstructor`. Single public method `execute(...)`.
7. **Command + Handler (if applicable)** — `core/mediator/command/*Command.java` (record) and `infra/mediator/handler/*CommandHandler.java`. Use `MANDATORY` on the synchronous handler.
8. **Controller** — endpoint in `inbound/http/*Controller.java` only delegating to UC. Path with `PREFIX_PATH`.
9. **Integration test** — under `src/test/java/.../integration/`, extending `BaseIntegrationTest`, annotated with `@QuarkusTest`. Mock external borders (Kafka producer, S3, etc.) with `@InjectMock`. Given/When/Then scenarios with `@DisplayName`.

---

## 6. Things you **should not** do

- Don't import `infra` or `inbound` packages from `core`.
- Don't access repository directly from controller — always via UC.
- Don't use `@Inject` on mutable fields; never `@Autowired`.
- Don't put domain logic in controllers, listeners, exception handlers, mappers or utils.
- Don't mock the database in integration tests — use Testcontainers (already configured in `BaseIntegrationTest`).
- Don't run `flyway.clean` outside tests; it's disabled in production.
- Don't expose `Entity` from endpoints — always convert to DTO/Record.
- Don't use Spring (`@Service`, `@Autowired`, `@Component`); use CDI/Jakarta. The only allowed Spring dependency is `quarkus-spring-data-jpa` for repositories.
- Don't edit migrations already applied; always create a new version.

---

## 7. Main environment variables

See `.env-example`. Summary of the most important ones:

| Variable                        | Use                                       |
| ------------------------------- | ----------------------------------------- |
| `APP_DB_URL` / `_USERNAME` / `_PASSWORD` | Postgres datasource              |
| `APP_TOKEN_SECRET`              | JWT secret (HMAC)                         |
| `APP_CORS_ALLOWED_ORIGINS`      | Allowed CORS origins                      |
| `APP_MAIL_*`                    | SMTP credentials (Mailer)                 |
| `APP_AWS_*`                     | AWS credentials + S3 bucket               |
| `KAFKA_BOOTSTRAP_SERVERS`       | Kafka cluster                             |

Dev defaults in `application.properties`. In tests (`src/test/resources/application.properties`) Mailer is mocked and Kafka uses `smallrye-in-memory`.

---

## 8. Generic rules (reusable)

Applicable to any Quarkus backend with Clean Arch + DDD. Kept in `.claude/rules/` for reuse across projects:

- [`architecture.md`](.claude/rules/architecture.md) — Clean Architecture + DDD: layers, dependencies, suffixes, aggregates.
- [`dependency-injection.md`](.claude/rules/dependency-injection.md) — Constructor + `@RequiredArgsConstructor`, CDI scopes.
- [`mediator.md`](.claude/rules/mediator.md) — Mediator pattern with Command/Handler (sync + async).
- [`gateways.md`](.claude/rules/gateways.md) — Port-adapter (interface in core, impl in infra).
- [`inbound.md`](.claude/rules/inbound.md) — Thin controllers/listeners: only adapt and delegate.
- [`infra-layer.md`](.claude/rules/infra-layer.md) — Infra layer contents (DTOs, handlers, interceptors, services).
- [`exceptions.md`](.claude/rules/exceptions.md) — Exception hierarchy and ExceptionMappers.
- [`flyway-migrations.md`](.claude/rules/flyway-migrations.md) — Versioning, immutability, best practices.
- [`testing.md`](.claude/rules/testing.md) — F.I.R.S.T, integration with Testcontainers, mocks/stubs/spies/fakes, Quarkus Test.
- [`quarkus-best-practices.md`](.claude/rules/quarkus-best-practices.md) — Quarkus best practices (transactions, configuration, reactive messaging, native tests).
- [`java-modern.md`](.claude/rules/java-modern.md) — Java 21+/25 (records, pattern matching, sealed, virtual threads).
