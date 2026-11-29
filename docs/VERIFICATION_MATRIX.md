# Verification Matrix

| Area | Tool/Command | Status | Evidence | Notes |
|---|---|---|---|---|
| Unit/Slice tests | `mvn -B -DskipITs verify` | Pass (measured) | `BUILD SUCCESS` (2026-11-29 22:03:31+02:00). JaCoCo check passed. | Includes unit/slice tests and coverage ratchet in verify lifecycle. |
| JaCoCo line/branch coverage | `mvn -B -DskipITs verify` (jacoco:check) | Pass (measured) | INSTRUCTION 2508/3729 (67.26%), LINE 438/634 (69.09%), BRANCH 115/236 (48.73%) from `target/site/jacoco/jacoco.xml` | Ratchet in `pom.xml`: LINE>=0.53, BRANCH>=0.45. Thresholds not lowered. |
| PIT mutation | `mvn -B -DskipITs org.pitest:pitest-maven:mutationCoverage` (full scope) | Pass baseline / ratcheted (measured) | `target/pit-reports/mutations.xml`: 286 mutations, 64 KILLED, 123 SURVIVED, 99 NO_COVERAGE, 22.38% mutation score | Ratchet set in `pom.xml`: `<mutationThreshold>22</mutationThreshold>`. Scope `com.codeinsight.analyzer.*`, excludes `ui.*` and `CodeInsightApplication`. |
| Real Postgres IT | `DOCKER_API_VERSION=1.44 TESTCONTAINERS_RYUK_DISABLED=true mvn -B -Dtest=RepoCachePostgresIT -DfailIfNoSpecifiedTests=false test` | Pass (measured) | `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` | Testcontainers 1.21.4, Postgres 16. Validates bytea store/restore. |
| Neon Postgres smoke | Neon MCP + env-gated tests | Partial (measured infra / not app-smoked) | Neon project `codeinsight-analyzer-java` (`super-lab-15794175`, `org-little-forest-43888334`, `aws-us-east-2`, PG18) created via Neon MCP | App-level Neon smoke not run; credentials not committed. |
| Docker image build | `docker build --no-cache -t codeinsight-analyzer-java:local .` | Pass (measured) | Image `codeinsight-analyzer-java:local` rebuilt after dependency remediations | Runtime-only Dockerfile uses prebuilt jar. |
| Docker compose smoke | `docker compose -f docker-compose.smoke.yml up -d --build` + curl | Pass (measured) | `GET /actuator/health` => `{"status":"UP"}`, `GET /` => `200` | Smoke stack torn down after verification. |
| Render deploy smoke | Render MCP/API | Blocked | N/A | No `codeinsight-analyzer-java` Render service configured; `git remote -v` empty. Requires push to target repo and Render env vars/secrets confirmation. |
| Semgrep | `semgrep scan --config p/java --config p/spring --json --output ...` | Pass (measured) | `0 findings` (Semgrep 1.182.1) | Scanned `src/main/java`. |
| Gitleaks | `docker run --rm -v "$(pwd)":/repo zricethezav/gitleaks:latest ...` | Pass (measured) | `no leaks found`, 5 commits scanned, report `target/gitleaks.json` | Dockerized scan. |
| SpotBugs | `mvn -B -DskipITs spotbugs:check` | Pass (measured) | `BugInstance size is 0` in `target/spotbugsXml.xml` | 19 prior findings remediated. |
| ZAP baseline | `docker run --rm --network host -v ... ghcr.io/zaproxy/zaproxy:stable zap-baseline.py -t http://localhost:18080 -I -m 2` | Pass with warnings (measured) | `FAIL-NEW: 0, WARN-NEW: 11, PASS: 57`; reports `target/zap/zap.html`, `target/zap/zap.json` | Baseline passive scan only; not a full DAST. |
| Trivy image vuln scan | `docker run --rm -v /var/run/docker.sock:/var/run/docker.sock -v trivy-cache:/root/.cache/trivy aquasec/trivy:latest image --scanners vuln --severity HIGH,CRITICAL ...` | Partial (measured) | 2 CRITICAL residuals in `org.springframework:spring-webmvc:6.2.19`: CVE-2026-47884, CVE-2026-47890 (fixed 7.0.9) | Java DB downloaded/used. Remediations applied: Boot 3.5.14, Spring Framework 6.2.19, Tomcat 10.1.59, Netty 1.137.Final, Jackson 2.21.7, Guava 33.7.2-jre, Micrometer 1.15.12, commons-fileupload2 2.0.0-M5, postgresql 42.7.12, jsoup 1.23.2. **Accepted residual risk (simple):** fixed version 7.0.9 is Spring Framework 7.x major line, incompatible with current Boot 3.5.x/Spring 6.2.x stack; no `XsltView`/XSLT view/SSE view usage found in `src/main/java`. Do not pin 7.x alone. Revisit during planned Boot 4/Framework 7 migration. |
| OWASP Dependency-Check | Docker `owasp/dependency-check:12.1.1` with NVD API key | In progress (measured) | Background run `bgp_228ff39f9001wyEkmcH8RVON8y` running with clean NVD DB cache; `target/dependency-check` report not generated yet. | Previous run failed/incomplete due key/schema issues; rerun started. Record final HTML/JSON report and CVE summary when complete. |

## Dependency Remediation Evidence (2026-11-29)

| Component | Before | After | Source |
|---|---:|---:|---|
| Spring Boot parent | 3.5.0 | 3.5.14 | `pom.xml` |
| spring-webmvc | 6.2.7 | 6.2.19 | Trivy, dependency tree |
| tomcat-embed-core | 10.1.41 | 10.1.59 | dependency pin |
| netty-* | 4.1.119.Final | 4.1.137.Final | dependency tree |
| jackson-core/databind | 2.18.x/2.21.2 observed | 2.21.7 | dependency tree / Trivy |
| guava | 33.4.0-jre | 33.7.2-jre | dependency tree / Trivy |
| micrometer-core | 1.15.11 | 1.15.12 | dependency tree / Trivy |
| postgresql | 42.7.5 | 42.7.12 | pom pin |
| jsoup | 1.18.3 | 1.23.2 | pom pin |
| commons-fileupload2 | transitive vulnerable | 2.0.0-M5 | pom pin |

## Ratchet Policy

- Coverage/mutation thresholds may only increase from measured baselines.
- Current ratchets: JaCoCo LINE>=0.53, BRANCH>=0.45; PIT mutationThreshold>=22%.
