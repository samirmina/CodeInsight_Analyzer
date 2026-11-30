# Verification Matrix (Measured Evidence)

## Current local verification (2026-11-30)
| Item | Status | Evidence |
|---|---|---|
| `mvn -B -DskipITs -Dcyclonedx.skip=true test jacoco:report jacoco:check@check` (with `VAADIN_OFFLINE_KEY`) | PASS | 22 tests, 0 failures, 0 errors, 0 skipped. JaCoCo LINE 68.30% (530/776), BRANCH 50.00% (135/270), INSTR 65.69% (2996/4561). Ratchets pass: LINE>=0.53, BRANCH>=0.45. |
| Targeted UI tests | PASS | `MainLayoutTest`, `RunDetailViewTest`, `AnalyzeViewTest`, `CacheStatusViewTest`, `RunsViewTest` (6 tests). |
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

## Dependency-Check (CI artifact, run 46509355045)
- Artifact: `dependency-check-report` (`dependency-check-report.json/html`, 2026-11-30T19:39:25Z)
- Measured: **201 dependencies scanned, 43 vulnerabilities (7 CRITICAL, 10 HIGH, 24 MEDIUM, 2 LOW)**.

| Dependency | Vulns | Severities | CVEs / Notes | Disposition |
|---|---:|---|---|---|
| `spring-core-6.2.19.jar` | 17 | C/H/M/L | CVE-2026-47884/47890/47891/47892/59313/59283/47885/47886/47888/47889/47893/59282/47883/47887/59281/59280/59314 | **Residual risk**. 6.2.19 is latest 6.2.x; fixed versions require Framework 7 / Boot 4 migration. Major upgrade planned separately. |
| `spring-security-core-6.5.10.jar` | 10 | C/H/M | CVE-2026-59270/47838/40988/41707/47841/47842/41706/59276/41003/41694 | **Bumped locally to 6.5.11** (`536a1ca`/pending CI). Verify next DC run. |
| `log4j-api-2.24.3.jar` | 3 | M | CVE-2026-34479/34477/49844 | **Bumped locally to log4j2 2.26.1** via property; verify next DC run. |
| `spring-boot-3.5.14.jar` | 2 | M | CVE-2026-41001/40992 | **Bumped locally to Boot 3.5.16**; verify next DC run. |
| `spring-boot-starter-data-jpa-3.5.14.jar` | 2 | M | CVE-2026-41001/40992 | **Bumped locally to Boot 3.5.16**; verify next DC run. |
| `vaadin-core-24.7.20.jar` | 2 | M/L | CVE-2026-2742/2741 | **Needs triage/remediation**. Check 24.7.x/24.8+ compatibility and Vaadin advisory applicability. Not auto-bumped in this pass. |
| `netty-codec-memcache/mqtt/transport-4.1.137.Final.jar` | 3 | M | CVE-2026-89044 | **Bumped locally to Netty 4.1.141.Final**; verify next DC run. |
| `org.eclipse.jgit-7.2.0...jar` | 1 | M | CVE-2025-4949 | **Bumped locally to 7.8.1.202611041320-r**; verify next DC run. |
| `reactor-netty-core-1.2.18.jar` | 1 | M | CVE-2026-47874 | **Real CVE, not CPE FP**. CPE suppression kept only for `cpe:/a:netty:netty` misidentification. Remediation requires compatible reactor-netty fix; evaluate bump after confirming Boot 3.5.16 compatibility. |
| `spring-data-jpa-3.5.12.jar` | 1 | M | CVE-2026-47834 | **Bumped locally to Spring Data BOM 2025.0.13**; verify next DC run. |
| `vaadin-dev-bundle-24.7.20.jar: generated-flow-imports...js` | 1 | M | CVE-2021-3163 (Quill/slab) | **Suspected FP / dev-bundle scope**; requires evidence-based triage before suppression. Not suppressed. |

## AGENTS 5.2 test-type status
| Type | Status | Evidence / Next |
|---|---|---|
| Unit | Measured | JUnit 5 tests pass locally/CI. |
| Integration | Partial | Testcontainers/Postgres/Flyway tests exist; needs broader coverage. |
| Component | Partial | Service-level tests exist; expand boundaries. |
| API/REST | N/A currently | No REST controllers exposed; Vaadin UI app. Document if endpoints added. |
| Contract | Not measured | Add Pact/Spring Cloud Contract only when external contract exists. |
| E2E | Not measured | Add Playwright for Java against running app. |
| UI | Partial | Karibu tests for Analyze/Runs/RunDetail/MainLayout/CacheStatus. |
| System | Not measured | Full system run against requirements pending. |
| Acceptance/BDD | Not measured | Add Cucumber scenarios incrementally. |
| Smoke | Partial | Docker/ZAP smoke; post-deploy Render smoke pending explicit confirmation. |
| Sanity | Measured | Targeted test subsets run during changes. |
| Regression | Partial | Existing tests + CI; add failing-case regressions per bug. |
| Exploratory | Not measured | Manual session; log findings as issues. |

## Blockers / pending confirmation
- **Render/Neon deploy smoke**: blocked pending explicit user confirmation. No deploy/secrets wiring performed.
- **CI DC re-run**: pending after push of dependency/test updates; use artifact evidence before changing dispositions.
