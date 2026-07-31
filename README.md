# TraceCore

**A self-observing DevOps Command Center — built for hackathon problem
statement ROW-52 (Cloud & DevOps).**

> Ship a sample application with logs, metrics, and traces in one dashboard.

TraceCore's core feature — triggering and monitoring a simulated 5-stage
deploy pipeline — is deliberately chosen so that *using the product* is what
generates the logs, metrics, and traces the problem statement requires.
Observability isn't a feature bolted onto TraceCore. Observability **is**
TraceCore. See [`docs/architecture.md`](docs/architecture.md) for the full
design rationale.

## Mandatory Requirements Coverage

| Requirement | How TraceCore satisfies it |
|---|---|
| Sample Application | The 5-stage simulated deploy pipeline (Build → Security Scan → Deploy → Health Check → Notify), with real JWT auth, RBAC, and a Postgres-backed domain model |
| OpenTelemetry | OTel Java Agent (auto HTTP/JDBC instrumentation) + manual spans around each pipeline stage, tagged with `deploy.id`/`deploy.target` |
| Prometheus | Scrapes `/actuator/prometheus`; infra metrics (Actuator/Micrometer) + 4 hand-registered business metrics |
| Grafana | One unified dashboard (`observability/grafana/dashboards/tracecore-dashboard.json`), auto-provisioned |
| Unified dashboard (logs+metrics+traces) | Headline → Metrics → Traces → Logs rows on one dashboard, linked by `$deployId`/`$traceId` variables |
| SLOs | 5 SLOs defined in [`docs/slos-alerts.md`](docs/slos-alerts.md) |
| Alert Rules | 5 Grafana-managed alert rules, provisioned from `observability/grafana/provisioning/alerting/rules.yaml` |
| Incident Runbook | A working state machine (`DETECTED→DIAGNOSING→RESOLVED→VERIFIED→RECOVERED`) on the in-app Incident Board, documented in [`docs/runbook.md`](docs/runbook.md) |
| Demo Traffic Generator | `DemoTrafficGeneratorService`, active under the `demo` Spring profile, triggers a deploy every ~3s with a small chance of failure |

## Tech Stack (locked — see `docs/architecture.md`)

Java 21 · Spring Boot 3 · Maven · PostgreSQL · Spring Security + JWT (JJWT) ·
Thymeleaf + vanilla JS (no build step) · OpenTelemetry · Prometheus · Grafana ·
Tempo · Loki · Docker Compose · Bucket4j rate limiting.

## Quick Start

```bash
cp .env.example .env        # edit JWT_SECRET / DB_PASSWORD if you like
docker compose up -d --build
```

This brings up: the app, PostgreSQL, the OpenTelemetry Collector, Prometheus,
Tempo, Loki, and Grafana. Wait ~30-60s for everything to become healthy, then:

| URL | What |
|---|---|
| http://localhost:8080 | TraceCore app (redirects to login) |
| http://localhost:3000 | Grafana — the unified dashboard (anonymous Admin access enabled for judging convenience) |
| http://localhost:9090 | Prometheus |

### Demo Credentials

| Username | Password | Role |
|---|---|---|
| `admin.demo` | `TraceCore#2025Admin` | ADMIN |
| `demo.engineer` | `TraceCore#2025Eng` | ENGINEER |

**Change these immediately if you deploy this anywhere beyond a hackathon
demo** — see `DataSeeder.java`.

### Running Locally Without Docker

```bash
mvn clean package -DskipTests
java -jar target/tracecore.jar
```

This runs against the in-memory H2 fallback database (Section 2 locked
stack) with no observability backends — useful for a quick local check of the
app itself, but Grafana/Prometheus/Tempo/Loki require `docker compose up -d`.

## Live Demo Script

1. Log in as `demo.engineer` at `/login`.
2. Watch the Command Center (`/dashboard`) — the demo traffic generator is
   already producing a believable mix of successful and failed deploys.
3. Trigger a manual deploy from the "Trigger Deploy" card.
4. Click the trace ID next to any deploy, or open Grafana directly, to show
   the correlated logs+metrics+traces for that one deploy.
5. Log in as `admin.demo`, go to the Command Center, and click **🔥 Break the
   Build** — a guaranteed, repeatable failure for the judges.
6. Go to `/incidents` — a new incident appears in `DETECTED`. Walk it through
   `DIAGNOSING → RESOLVED → VERIFIED → RECOVERED`, attaching a root-cause note.
7. Show the corresponding Grafana alert firing (or having fired) during the
   failure window.
8. Before the next judge visit, hit **Reset Demo State** on `/admin`.

## Project Structure

See Section 5 of the constitution for the full locked folder layout. At a
glance:

```
src/main/java/com/tracecore/
  config/       — security, CORS, JWT, rate limiting, OTel tracer, demo seeding
  controller/   — HTTP boundary (auth, deploy, incident, chaos, admin, views)
  service/      — all business logic (pipeline orchestration lives here)
  repository/   — Spring Data JPA interfaces
  model/        — JPA entities
  dto/          — request/response shapes
  security/     — JWT filter/util, UserDetailsService
  exception/    — GlobalExceptionHandler + custom exceptions
src/main/resources/
  templates/    — Thymeleaf page shells (Obsidian Circuit theme)
  static/       — theme.css, vanilla JS, bundled icons
observability/  — OTel Collector, Prometheus, Tempo, Grafana provisioning + dashboard
docs/           — architecture.md, runbook.md, slos-alerts.md
```

## Security Posture

JWT (HS256, 15-min expiry) · BCrypt(10) password hashing · RBAC enforced at
both controller (`@PreAuthorize`) and service level · explicit CORS
allow-list, no wildcards · secure headers (CSP, `X-Frame-Options: DENY`,
`X-Content-Type-Options`) · Bucket4j rate limiting on `/auth/login` and
`/deploys` · append-only audit log · sanitized global error handler (no raw
stack traces ever reach the client). Full detail in `docs/architecture.md`
and the constitution Section 8.

## Future Scope (explicitly out of scope for this build)

Real CI/CD integration, real Kubernetes deploys, multi-tenancy, Flyway/
Liquibase migrations, a Prometheus-backed failed-login-spike metric, token
refresh. See the constitution Section 3.2 and Section 15 for why these are
deliberate non-goals here, not oversights.

## Governance

This project was built against a locked **TraceCore Master Constitution**
(not included in this deliverable). No stack substitution, architecture
change, or scope addition was made without checking that document first.
