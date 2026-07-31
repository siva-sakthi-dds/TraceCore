# Incident Runbook

_Summarizes Section 10.3 of the TraceCore Master Constitution. This runbook is
implemented as working software — the Incident Board at `/incidents` — not
just this document (Section 9.8, a deliberate differentiator)._

## Incident Lifecycle

```
DETECTED → DIAGNOSING → RESOLVED → VERIFIED → RECOVERED
```

Each transition is guarded in code (`Incident.transitionTo`) — the UI cannot
push an incident into an invalid state, and only an ADMIN can advance one
(`PATCH /api/v1/incidents/{id}/transition`).

### 1. Detection

An alert fires in Grafana, or the "Break the Build" chaos control
(`POST /api/v1/chaos/break-the-build`, ADMIN-only) is triggered. Either way, a
failed deploy causes `DeployPipelineService` to call
`IncidentService.createIncident`, creating an `Incident` row in `DETECTED`.

### 2. Diagnosis

Open the unified Grafana dashboard (`http://localhost:3000`), paste the
failing deploy's trace ID into the `$traceId` dashboard variable (visible next
to the deploy on the Command Center and Deploy Detail pages), and inspect the
trace waterfall and correlated logs to identify the failing stage. Advance the
incident to `DIAGNOSING` from the Incident Board.

### 3. Resolution

Apply the matching fix:
- **Chaos-triggered failure** — this is expected; no real fix is needed beyond
  noting it in the root-cause note when advancing to `RESOLVED`.
- **Organic failure** — restart the affected container (`docker compose restart
  app`), or note a rollback plan.

Attach a `rootCauseNote` when transitioning to `RESOLVED`
(`PATCH /api/v1/incidents/{id}/transition` with `targetStatus: RESOLVED`).

### 4. Verification

Confirm metrics are back under SLO (see `docs/slos-alerts.md`) for two
consecutive minutes — watch `tracecore_deployments_failed_total`'s rate and the
p95 latency panel on the dashboard. Advance to `VERIFIED`.

### 5. Recovery

Normal traffic resumes (the demo traffic generator keeps producing a
believable mix of success/failure automatically). The status banner returns to
"All Systems Nominal." Advance to `RECOVERED`.

### 6. Post-Incident Review

The `rootCauseNote` attached in step 3 stands in as the post-incident summary:
root cause, and — since `created_at`/`updated_at` are tracked on every
`Incident` row — detection and resolution timestamps are recoverable directly
from the `incidents` table via `GET /api/v1/incidents/{id}`.

## Quick Reference — On-Call Actions

| Symptom | First diagnostic step |
|---|---|
| Deploy Pipeline Slowdown alert | Open Tempo trace for the slow deploy; check which of the 5 stages is the outlier |
| Elevated Deploy Failures alert | Check `GET /api/v1/incidents` for a cluster of `DETECTED` rows; check container logs |
| Security-Scan Timeout alert | Check `security-scan`-tagged spans in Tempo for the affected deploys |
| Service Down alert | `docker compose ps`, then `docker compose logs app`; verify Postgres is healthy |
| Failed Login Spike | Query `GET /api/v1/admin/audit-logs` for repeated `LOGIN_FAILED` entries |

## Reset Between Judge Visits

`POST /api/v1/admin/reset-demo-state` (ADMIN-only, also available as a button
on `/admin`) clears all deploys and incidents so dashboards start fresh — the
demo traffic generator will repopulate them within seconds under the `demo`
Spring profile.
