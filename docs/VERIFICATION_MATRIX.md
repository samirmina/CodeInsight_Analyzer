# Verification Matrix (Measured Evidence)

## Current local verification (2026-12-01)
| Item | Status | Evidence |
|---|---|---|
| `mvn -B -DskipITs -Dcyclonedx.skip=true test jacoco:report jacoco:check@check` (with `VAADIN_OFFLINE_KEY`) | PASS | 25 tests, 0 failures, 0 errors, 0 skipped (local). JaCoCo LINE 85.05% (660/776), BRANCH 54.81% (148/270), INSTR 85.77% (3912/4561). Ratchets pass: LINE>=0.84, BRANCH>=0.53. |
| Targeted UI tests | PASS | `MainLayoutTest`, `RunDetailViewTest`, `AnalyzeViewTest`, `CacheStatusViewTest`, `RunsViewTest` (6 tests). |
| Service/registry tests | PASS | `AnalysisRunRegistryTest`, `RepoCacheMetricsTest`, expanded `RuleEngineTest`. |
| Smoke (@SpringBootTest context load) | Not retained | `SmokeApplicationTest` created locally and renamed to `.disabled` (45s) to avoid slow CI/flaky boot; not a measured gate. Reintroduce only if needed with a fast slice or dedicated smoke job. |
| Semgrep `p/java,p/spring` | PASS | 0 findings. |
| Gitleaks | PASS | No leaks. |
| SpotBugs | PASS | 0 bugs. |
| ZAP baseline | PASS (new) | FAIL-NEW 0, WARN-NEW 11, PASS 57. |
| Trivy image scan (rebuilt image) | KNOWN RISK | 2 CRITICAL in `spring-webmvc 6.2.19` (CVE-2026-47884, CVE-2026-47890; fixed 7.0.9, Boot/Framework major migration). OS 0 HIGH/CRITICAL. |
| PIT mutation baseline | MEASURED | 286 mutations, 64 killed, 123 survived, 99 no_coverage, 22.38%; threshold 22 (`failWhenNoMutations=false`). |

## CI evidence
- PR: https://github.com/samirmina/CodeInsight_Analyzer/pull/1 (`feature/java-vaadin-port` -> `java-port-base`)
- Run: https://github.com/samirmina/CodeInsight_Analyzer/actions/runs/46509355045 (green, 2026-11-30)
  - build-test: success
  - security-scan: success
  - dependency-check: success

## Dependency-Check (CI artifact, run 46515560843, head ea1606d)
- Artifact: `dependency-check-report` (`dependency-check-report.json/html`, 2026-11-30)
- Measured: **201 dependencies scanned, 27 vulnerabilities (7 CRITICAL, 8 HIGH, 10 MEDIUM, 2 LOW)**.
- Delta vs run 46509355045 (43 vulns): **-16** after dependency bumps; Boot/log4j/JGit/Netty/boot-starter-data-jpa CVEs cleared; spring-security reduced 10->5.

| Dependency | Vulns | Severities | CVEs / Notes | Disposition |
|---|---:|---|---|---|
| `spring-core-6.2.19.jar` | 17 | C/H/M/L | CVE-2026-47884/47890/47891/47892/59313/59283/47885/47886/47888/47889/47893/59282/47883/47887/59281/59280/59314 | **Residual risk**. 6.2.19 is latest 6.2.x; fixed versions require Framework 7 / Boot 4 major migration. Major upgrade planned separately. |
| `spring-security-core-6.5.11.jar` | 5 | C/H/M | CVE-2026-59270/41707/47841/47842/59276 | **Residual/triage**. 6.5.11 is latest 6.5.x at time of check; monitor for 6.5.12+ or advisory mitigation. Reduced from 10. |
| `vaadin-core-24.7.20.jar` | 2 | M/L | CVE-2026-2742/2741 | **Needs triage/remediation**. 24.7.20 is latest 24.7.x checked; assess 24.8+ compatibility / advisory applicability before bump. |
| `reactor-netty-core-1.2.18.jar` | 1 | M | CVE-2026-47874 | **Real CVE, not CPE FP**. CPE suppression remains CPE-only. 1.2.18 is latest 1.2.x checked; evaluate 1.3.x/Boot compatibility carefully. |
| `spring-data-jpa-3.5.13.jar` | 1 | M | CVE-2026-47834 | **Residual/triage**. 3.5.13 latest 3.5.x checked via Spring Data BOM 2025.0.13; monitor patch. |
| `vaadin-dev-bundle-24.7.20.jar: generated-flow-imports...js` | 1 | M | CVE-2021-3163 (Quill/slab) | **Suspected FP / dev-bundle scope**; requires evidence-based triage before suppression. Not suppressed. |

## AGENTS 5.2 test-type status
| Type | Status | Evidence / Next |
|---|---|---|
| Unit | Measured | JUnit 5 tests pass locally/CI (25 tests, 0 failures). |
| Integration | Partial | Testcontainers/Postgres/Flyway/cache eviction tests exist; broader DB/service integration still needed. |
| Component | Partial | Service-level tests exist (`AnalysisRunRegistryTest`, `RepoCacheMetricsTest`, git/service tests); expand boundaries. |
| API/REST | N/A (2026-12-01) | No REST controllers exposed; Vaadin server-side UI only. Revisit if REST endpoints added. |
| Contract | N/A (2026-12-01) | No external API consumer/provider contract in scope. Add Pact/Spring Cloud Contract when a contract exists. |
| E2E | Not measured (2026-12-01) | No Playwright-for-Java suite run. Incremental next step: add Playwright smoke for Analyze/Run detail when CI/browser harness is added. |
| UI | Partial | Karibu tests for Analyze/Runs/RunDetail/MainLayout/CacheStatus. |
| System | Not measured (2026-12-01) | Full system requirements validation not executed. Next: define system checklist against README/requirements and run in CI/release workflow. |
| Acceptance/BDD | Not measured (2026-12-01) | No Cucumber/BDD scenarios. Next: add minimal Cucumber scenarios for analyze-run happy path. |
| Smoke | Partial (2026-12-01) | Docker/ZAP smoke measured. Spring context smoke test attempted (PASS, 45s) and renamed `.disabled` to avoid CI drag; post-deploy Render smoke blocked pending explicit confirmation. |
| Sanity | Measured | Targeted subsets run during changes (`MainLayoutTest`, `RunDetailViewTest`, etc.). |
| Regression | Partial | Existing tests + CI green; add failing-case regressions per bug. |
| Exploratory | Not measured (2026-12-01) | No logged exploratory session/issues in this pass. Next: run timeboxed manual session and file issues. |

## AGENTS 5.5 non-functional/runtime/deployment checks
| Check | Status | Evidence / Next |
|---|---|---|
| Performance (Load/Stress/Soak/Spike) | Not measured (2026-12-01) | No JMeter/Gatling Java DSL run. Next: add minimal Gatling smoke profile in CI/manual job. |
| Security SAST/DAST/dependency scan | Measured/partial | Semgrep 0 findings; ZAP baseline FAIL-NEW 0/WARN-NEW 11; Trivy image 2 CRITICAL spring-webmvc residuals; DC 27 vulns with triage in matrix. |
| Resilience/Chaos/Concurrency/Fuzz/Compatibility | Not measured (2026-12-01) | No chaos/failure-injection, fuzz (Jazzer), concurrency stress, or Java compatibility matrix run. |
| Runtime/profiling | Not measured (2026-12-01) | No JFR, heap/thread dump, Actuator metric capture, or EXPLAIN ANALYZE evidence. |
| Deployment checks | Partial (2026-12-01) | Docker image build/smoke and ZAP measured locally; container scan measured. Render/Neon post-deploy smoke blocked pending explicit confirmation. |
| UI/Web a11y/visual/responsive/cross-browser/perf | Not measured (2026-12-01) | No axe/visual regression/responsive/cross-browser/web-perf run. Next: add Playwright+axe smoke when E2E harness added. |

## Phase 4 deploy smoke (2026-12-01, user confirmed)
| Item | Status | Evidence |
|---|---|---|
| Render service | LIVE | `srv-dc72jugn74is73ed9ojg` (`codeinsight-analyzer-java`, Oregon, Docker, autoDeploy off), URL https://codeinsight-analyzer-java.onrender.com |
| Neon DB wiring | CONFIGURED | Neon project `super-lab-15794175` (`codeinsight-analyzer-java`, aws-us-east-2); Render env vars set for production profile/DB connection (values not recorded). |
| Deploy | LIVE | `dep-dc72q4gn74is73edt9kg` commit `cb00ae2` status `live`, finished 2026-12-01T02:14:41Z. Prior failures: `dep-dc72juon74is73ed9ps0` build_failed (Dockerfile expected prebuilt target), `dep-dc72komk1f9s738c64e0` build_failed (Vaadin offline key missing in Docker build). |
| Smoke `/actuator/health` | PASS | `{"status":"UP","groups":["liveness","readiness"]}` |
| Smoke `/` | PASS | HTTP 200 |

## Blockers / pending confirmation
- **CI DC re-run for latest commits**: dependency-check artifact 46515560843 (head ea1606d) is the latest measured DC evidence; later commits were docs/test/Dockerfile changes, no dependency manifest change requiring re-triage beyond recorded residuals.
- **Render deploy smoke**: completed with explicit user confirmation.
