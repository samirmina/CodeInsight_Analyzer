# Verification Matrix

| Area | Tool/Command | Status | Evidence | Notes |
|---|---|---|---|---|
| Unit/Slice tests | `mvn -B -DskipITs test` | Pass (measured) | `Tests run: 10, Failures: 0, Errors: 0, Skipped: 0` (2026-11-29) | Includes rules, analysis, cache(H2), git validation, architecture, 2 Karibu UI tests |
| JaCoCo line/branch coverage | `mvn -B -DskipITs verify` | Pass (measured) | INSTRUCTION 2390/3635 (65.75%), LINE 410/613 (66.88%), BRANCH 99/216 (45.83%) from `target/site/jacoco/jacoco.xml` | `jacoco:check` ratchet: LINE>=0.53, BRANCH>=0.45 |
| PIT mutation | `mvn -B -DskipITs org.pitest:pitest-maven:mutationCoverage` | Partial / Not final | Partial `target/pit-reports/mutations.xml`: 242 mutations, 35 detected (KILLED+TIMED_OUT), 14.46% | Run incomplete; no ratchet set until full report captured |
| Testcontainers Postgres IT | `mvn -B -Dtest=RepoCachePostgresIT test` | Skipped in this env | `Tests run: 1, Failures: 0, Errors: 0, Skipped: 1` with `DOCKER_API_VERSION=1.44` | Testcontainers 1.20.6 Docker client too old for Docker 29.x API in this WSL env; IT is Docker-gated. Needs compatible Testcontainers/docker-java or env fix |
| Neon Postgres smoke | env-gated | Not measured | N/A | Requires Neon credentials; no secrets in code |
| Docker image build | `docker build -t codeinsight-analyzer-java:local .` | In progress / not completed | `/tmp/docker-build.log` shows Maven deps downloading in build container | Long-running; no final image confirmed |
| Docker compose smoke | `docker compose up --build -d` + `/actuator/health` | Not measured | N/A | Blocked on image build completion |
| Render deploy | Render MCP/env secrets | Not measured | N/A | Requires Render/Neon secrets and deploy smoke |
| Security scans | OWASP DC/Trivy/SpotBugs/Semgrep/gitleaks/ZAP | Not measured | N/A | Not wired/run |
| Performance | JMH/Gatling/JMeter | Not measured | N/A | No harness run |

## Code Changes (feature/hardening)

- `RepoCacheEntry.archiveBlob`: `@Lob` + `@JdbcTypeCode(Types.BINARY)` for Postgres bytea.
- `GitRepositoryService`: GitHub HTTPS URL validation, ref allowlist/sanitization, clone timeout, repo size limit.
- `AnalysisRunRegistry`: `MAX_RUNS=200` eviction by oldest `updatedAt`.
- Added Karibu UI tests and Docker-gated Postgres IT.

## Ratchet Policy

- Coverage/mutation thresholds may only increase from measured baselines.
- Current ratchet: JaCoCo LINE>=0.53, BRANCH>=0.45. PIT ratchet pending final measured run.
