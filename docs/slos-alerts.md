# SLOs & Alert Rules

_Summarizes Section 10 of the TraceCore Master Constitution._

## Service Level Objectives

| SLO | Target | Rationale |
|---|---|---|
| Deploy Success Rate | ≥ 99% (excluding intentional chaos runs) | Reflects the product's core reliability promise |
| Pipeline Latency (p95) | < 800ms end-to-end | Keeps the live demo feeling responsive |
| Security-Scan Stage Latency (p95) | < 250ms | Isolates the most trust-sensitive stage as independently accountable |
| API Availability | 99.5% successful health checks | Standard, easily explainable uptime bar |
| Error Rate | < 1% of API calls return 5xx | Simple, demo-testable reliability threshold |

## Alert Rules (Grafana-managed)

Alerts are provisioned directly in Grafana
(`observability/grafana/provisioning/alerting/rules.yaml`) against the
Prometheus datasource — no separate Alertmanager deployment, per Section 9.7.

| Alert | Trigger | Severity | Recommended Action |
|---|---|---|---|
| Deploy Pipeline Slowdown | p95 latency > 800ms for 2 min | Warning | Inspect per-stage span durations in Tempo; check DB pool saturation |
| Elevated Deploy Failures | Failure rate > 5% over 1 min | Critical | Check audit + error logs; consider pausing new deploys |
| Security-Scan Timeout | Scan-stage span p95 > 250ms sustained | Warning | Investigate scan-stage dependency/mock latency |
| Service Down | `/actuator/health` unreachable > 30s | Critical | Page on-call; restart service; verify DB connectivity |
| Failed Login Spike | > 10 failed logins/min from one IP | Critical (security) | See manual detection note below |

### Failed Login Spike — manual detection note

The rate limiter (`RateLimitConfig.LoginRateLimiter`, Bucket4j) already throttles
brute-force attempts at 10 requests/minute per client. Turning that into a
Prometheus-backed alert would require exporting a per-IP counter metric, which
is out of scope for the 5-hour build (Section 3.1 size ceiling). In this build,
a failed-login spike is instead visible by querying the audit log:

```
GET /api/v1/admin/audit-logs
```

and looking for repeated `LOGIN_FAILED` entries with the same `detail` field
within a short window. This is a documented, deliberate trade-off — the first
infrastructure investment if TraceCore is extended beyond hackathon scope would
be exporting this as a proper Prometheus counter.

## Business Metrics Backing These SLOs

| Metric | Type | Backs |
|---|---|---|
| `tracecore_deployments_success_total` | Counter | Deploy Success Rate |
| `tracecore_deployments_failed_total` | Counter | Deploy Success Rate, Elevated Deploy Failures |
| `tracecore_incidents_open` | Gauge | Open Incidents headline panel |
| `tracecore_pipeline_stage_duration_seconds` | Timer (tagged by `stage`) | Pipeline Latency, Security-Scan Timeout |
| `http_server_requests_seconds_*` (auto, Actuator) | Histogram | Request Rate, Latency Percentiles, Error Rate, API Availability |
| `up{job="tracecore-app"}` (auto, Prometheus) | Gauge | Service Down, Uptime headline panel |
