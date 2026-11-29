# Verification Matrix

| Area | Tool/Command | Status | Evidence | Notes |
|---|---|---|---|---|
| Unit/Slice tests | `mvn -B -DskipITs test` | Pass (measured) | `Tests run: 10, Failures: 0, Errors: 0, Skipped: 0` (2026-11-29) | Rules, analysis, cache(H2), git validation, architecture, Karibu UI tests |
| JaCoCo line/branch coverage | `mvn -B -DskipITs verify` | Pass (measured) | INSTRUCTION 2390/3635 (65.75%), LINE 410/613 (66.88%), BRANCH 99/216 (45.83%) from `target/site/jacoco/jacoco.xml` | `jacoco:check` ratchet: LINE>=0.53, BRANCH>=0.45 |
| PIT mutation | `mvn -B -DskipITs org.pitest:pitest-maven:mutationCoverage` | Partial / Not final | Partial `target/pit-reports/mutations.xml`: 203 mutations, 44 detected (KILLED+TIMED_OUT), 21.67%; report not closed | PIT process stalled/incomplete; no ratchet set until full report captured |
| Real Postgres IT | `DOCKER_API_VERSION=1.44 TESTCONTAINERS_RYUK_DISABLED=true mvn -B -Dtest=RepoCachePostgresIT -DfailIfNoSpecifiedTests=false test` | Pass (measured) | `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` | Testcontainers 1.21.4; validates bytea store/restore on Postgres 16 |
| Neon Postgres smoke | env-gated | Not measured | N/A | Requires Neon credentials; no secrets in code |
| Docker image build | `docker build -t codeinsight-analyzer-java:local .` | Pass (measured) | `codeinsight-analyzer-java:local 691MB` | Runtime-only Dockerfile using prebuilt jar (`Dockerfile.multistage.disabled` kept for reference) |
| Docker compose smoke | `docker compose -f docker-compose.smoke.yml up -d --build` + health probe | Pass (measured) | `curl http://localhost:18080/actuator/health` => `{"status":"UP"}` | Initial smoke failed due DB env var name mismatch (`DB_*` vs `DATABASE_*`); fixed in compose files. Stack torn down after smoke |
| Render deploy | Render MCP/env secrets | Not measured | N/A | Requires Render/Neon secrets and deploy smoke |
| Security scans - Semgrep | `semgrep scan --config p/java --config p/spring --json ... src/main/java` | Pass (measured) | `findings 0` | Semgrep 1.182.1; no findings reported |
| Security scans - OWASP Dependency Check | `mvn org.owasp:dependency-check-maven:check` | Not measured | N/A | Interrupted in prior session; not rerun to completion |
| Security scans - Trivy/gitleaks/SpotBugs/ZAP | CLI/tools | Not measured | N/A | Trivy/gitleaks/SpotBugs not installed; ZAP not run |
| Performance | JMH/Gatling/JMeter | Not measured | N/A | No harness run |

## Code Changes (feature/hardening)

- `RepoCacheEntry.archiveBlob`: `@Lob` + `@JdbcTypeCode(Types.BINARY)` for Postgres bytea.
- `GitRepositoryService`: GitHub HTTPS URL validation, ref allowlist/sanitization, clone timeout, repo size limit.
- `AnalysisRunRegistry`: `MAX_RUNS=200` eviction by oldest `updatedAt`.
- Added Karibu UI tests and Docker-gated/real Postgres IT.
- Docker smoke config added; compose env vars aligned to `DATABASE_*`.

## Ratchet Policy

- Coverage/mutation thresholds may only increase from measured baselines.
- Current ratchet: JaCoCo LINE>=0.53, BRANCH>=0.45. PIT ratchet pending final measured run.
