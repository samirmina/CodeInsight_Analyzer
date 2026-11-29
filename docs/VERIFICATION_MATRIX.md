# Verification Matrix

| Area | Tool/Command | Status | Evidence | Notes |
|---|---|---|---|---|
| Unit/Slice tests | `mvn -B -DskipITs test` | Measured (baseline) | `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0` on 2026-11-29 | Includes rules, analysis, cache(DataJpaTest/H2), git validation, architecture |
| JaCoCo line/branch coverage | `mvn -B clean verify` | Measured (baseline) | LINE 323/603 (53.56%), BRANCH 88/192 (45.83%), INSTRUCTION 1890/3535 (53.46%) from `target/site/jacoco/jacoco.xml` | JaCoCo `check` threshold set to baseline: LINE>=0.53, BRANCH>=0.45; ratchet only |
| PIT mutation | `mvn -B -DskipITs org.pitest:pitest-maven:mutationCoverage` | Partial/Not final | Partial `target/pit-reports/mutations.xml` observed: 242 mutations, 35 detected (KILLED+TIMED_OUT), 14.46% before run completion | PIT run was long-running in this session; final score must be captured from completed report before ratcheting |
| Vaadin UI tests (Karibu) | `mvn -B test -Dtest=*ViewTest` | Added, not executed in this session | `src/test/java/com/codeinsight/analyzer/ui/*ViewTest.java` | Requires Vaadin/Karibu test runtime; run in next verify pass |
| Testcontainers Postgres IT | `mvn -B verify -Dtest=RepoCachePostgresIT` | Added, not executed in this session | `src/test/java/com/codeinsight/analyzer/service/cache/RepoCachePostgresIT.java` | Docker available (`29.1.3`), but IT not executed yet |
| Neon Postgres smoke | env-gated IT | Not measured | N/A | Requires Neon credentials/env; no secrets in code |
| Docker image build | `docker build -t codeinsight-analyzer-java:local .` | Not measured | N/A | Docker installed; build not executed in this session |
| Docker compose smoke | `docker compose up --build -d` + `/actuator/health` | Not measured | N/A | Not executed in this session |
| Render deploy | Render MCP/env secrets | Not measured | N/A | Requires Render credentials and Neon env vars |
| Security scans | OWASP DC/Trivy/SpotBugs/Semgrep/ZAP | Not measured | N/A | Tools/scans not wired/run yet |
| Performance | JMH/Gatling/JMeter | Not measured | N/A | No harness run |

## Known Gaps Addressed in Code

- `RepoCacheEntry.archiveBlob` mapped with `@Lob` + `@JdbcTypeCode(Types.BINARY)` for Postgres bytea compatibility.
- `AnalysisRunRegistry` capped with MAX_RUNS eviction to prevent unbounded in-memory growth (analysis metadata is intentionally not persisted in DB).
- Added JaCoCo `check` execution and PIT plugin in `pom.xml`.
- Added Postgres Testcontainers IT and Karibu UI tests (source added).

## Next Measured Actions

1. Complete PIT run and record final mutation score; set PIT threshold to baseline (ratchet).
2. Run `mvn -B clean verify` including new UI + Testcontainers IT; capture Surefire/Failsafe/JaCoCo.
3. Build Docker image and run compose smoke with health check.
4. Add and run dependency/container/SAST scans; record findings by severity.
5. Deploy to Render with Neon env vars; smoke test `/actuator/health` and UI.
