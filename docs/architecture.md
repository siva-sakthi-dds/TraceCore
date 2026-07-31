# TraceCore Architecture

_Summarizes Section 4 of the TraceCore Master Constitution. If this file and the
constitution ever disagree, the constitution is the source of truth._

## What TraceCore Is

TraceCore is a compact, self-observing DevOps Command Center built for hackathon
problem statement **ROW-52** (Cloud & DevOps): *ship a sample application with
logs, metrics, and traces in one dashboard*. Its core feature — triggering and
monitoring a simulated deploy pipeline — is the mechanism that generates the
observability data the problem statement requires. Observability is not a
feature bolted onto TraceCore; it **is** TraceCore.

## The Pipeline

```
Authenticate → Build → Security Scan → Deploy → Health Check → Notify
```

`Authenticate` happens at the HTTP boundary (JWT filter) before a request ever
reaches `DeployPipelineService`. The five stages `DeployPipelineService`
orchestrates — Build, Security Scan, Deploy, Health Check, Notify — are each
wrapped in their own OpenTelemetry span, tagged with `deploy.id` and
`deploy.target`, and timed into the `tracecore_pipeline_stage_duration_seconds`
Micrometer timer.

A failure at any stage produces a correlated log line (via MDC: `traceId`,
`deployId`, `stage`), a metric increment, an error-tagged trace span, and an
`Incident` row that moves through a real state machine: `DETECTED → DIAGNOSING
→ RESOLVED → VERIFIED → RECOVERED`.

## High-Level Diagram

```
Browser UI (Thymeleaf + vanilla JS)
        │ HTTPS / JWT
        ▼
Spring Boot App — Auth · RBAC · Deploy Engine
Micrometer + OTel Java Agent
   │                 │
   │ JDBC             │ OTLP
   ▼                 ▼
PostgreSQL      OpenTelemetry Collector
(Deploys,             │      │      │
 Incidents,        Metrics Traces  Logs
 Audit Log)           │      │      │
                       ▼      ▼      ▼
                 Prometheus  Tempo  Loki (fallback: file)
                       └──────┴───────┘
                              ▼
                          Grafana
              (Unified: Logs + Metrics + Traces)
```

## Module Responsibilities

| Module | Responsibility |
|---|---|
| `config` | Wiring only — security filter chain, CORS, JWT properties, rate-limit beans, OTel Tracer bean, demo data seeding |
| `controller` | HTTP boundary only — request validation, delegation to services, response shaping |
| `service` | All business logic — pipeline orchestration, incident lifecycle, auth, notifications, demo traffic |
| `repository` | Spring Data JPA interfaces |
| `model` | JPA entities, including the `Incident` state-transition guard |
| `dto` | Request/response shapes with validation annotations |
| `security` | JWT filter, JWT utility, `UserDetailsService` |
| `exception` | One `GlobalExceptionHandler` + a small number of custom exceptions |

## Dependency Rules

- `controller` → `service`, `dto` only (never `repository`/`model` directly).
- `service` → `repository`, `model`, other `service` classes (never `controller`).
- `repository` → `model` only.
- `config`/`security` are cross-cutting; never depend on `controller`/`service`.

## Database Schema

Four tables: `users`, `deploys`, `incidents`, `audit_logs`. See the constitution
Section 6 for full column definitions. `spring.jpa.hibernate.ddl-auto=update`
plus a `CommandLineRunner` (`DataSeeder`) seeds two demo accounts — this is the
accepted trade-off for a 5-hour build; Flyway/Liquibase are the first
infrastructure investment if TraceCore is extended beyond hackathon scope.

## Locked Technology Stack

Java 21 · Spring Boot 3 · Maven · PostgreSQL (H2 fallback for local dev) ·
Spring Security + JJWT · Thymeleaf + vanilla JS · OpenTelemetry Java Agent +
Micrometer · Prometheus · Grafana · Tempo (Zipkin-compatible fallback) · Loki
(local-file fallback) · Docker Compose · Bucket4j.

No item on this list may be substituted without an explicit, written,
human-approved amendment to the constitution (Section 2, Section 17).
