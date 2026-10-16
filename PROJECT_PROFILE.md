# CodeInsight Analyzer — Project Profile for Portfolio

## Project Overview
**Intelligent Codebase Understanding Platform** — A full-stack automated code analysis tool that provides quality metrics, dependency visualization, and AI-powered explanations for Java/Kotlin codebases. Built with a modular Kotlin backend (Ktor, Gradle) and a React/Vite frontend with interactive graph visualization.

---

## Technical Stack

| Layer | Technologies |
|-------|-------------|
| **Backend** | Kotlin 2.0, JDK 21, Gradle 8, Ktor 2.x (Netty), Kotlinx Serialization, SLF4J |
| **Frontend** | React 18, Vite 5, React Router 6, React Flow 11, Tailwind CSS, Framer Motion, Recharts, Axios |
| **Analysis** | JavaParser (AST parsing), Custom Rule Engine (7 built-in rules), In-Memory Graph DB, Neo4j-ready interface |
| **AI/ML** | Rule-based Explanation Generator, LangChain4j integration (pluggable), Prompt Templates |
| **DevOps** | Gradle multi-module build, ESLint/Vitest, Environment-based config, Rate limiting, CORS, Auth |

---

## Architecture Highlights

- **Multi-module Gradle project** — 7 isolated modules (`core`, `model`, `rules`, `ai`, `storage`, `api`, `shared`) with clear separation of concerns
- **Parallel analysis pipeline** — Chunked file processing with coroutine-based concurrency (auto-scales to CPU cores, max 8 workers)
- **Pluggable rule engine** — 7 built-in rules across Complexity, SOLID, Code Smells categories; configurable thresholds via `ComplexityRuleConfig`
- **Dual storage abstraction** — `GraphDatabase` interface with `InMemoryGraph` (default) and `Neo4jGraphDatabase` (production-ready stub)
- **Secure-by-default API** — Bearer token auth (required via `API_KEYS` env), rate limiting (60 req/min global, 10 for analysis), path traversal protection
- **Real-time progress** — Server-Sent Events (SSE) with polling fallback for analysis status updates

---

## Key Features Delivered

1. **Code Quality Analysis** — Cyclomatic complexity, method/class size, Long Parameter List, God Class detection
2. **SOLID Principle Checking** — Single Responsibility, Interface Segregation rule implementations
3. **Dependency Visualization** — Interactive React Flow graph (files → classes → methods) with MiniMap, zoom, node details
4. **AI-Powered Explanations** — Rule-based generator produces human-readable explanations & actionable recommendations for top findings
5. **Learning Hub** — In-app educational content: Code Smells guide, SOLID principles with examples, Complexity scale reference, real examples from user's codebase with highlighted lines
6. **Agent-Focused Insights** — Explains *why* AI coding agents struggle with specific code patterns and provides fix commands
7. **Comprehensive Reporting** — SonarQube/PMD/Checkstyle-style report tabs with categorization, stats, and export-ready structure

---

## Project Metrics

| Metric | Value |
|--------|-------|
| **Backend LOC** | ~3,500 (Kotlin) |
| **Frontend LOC** | ~2,800 (React/JS/CSS) |
| **Modules** | 7 backend + 1 shared + 1 test |
| **Built-in Rules** | 7 (Complexity: 3, SOLID: 2, Code Smells: 2) |
| **API Endpoints** | 7 REST + SSE stream |
| **Test Coverage** | Unit + Integration tests added |
| **Security Fixes** | 30 bugs fixed (5 Critical, 5 High, 10 Medium, 10 Low) |

---

## Notable Engineering Achievements

- **Eliminated 30 security/quality bugs** — Hardcoded secrets, auth bypass, path traversal, memory leaks, race conditions, SSE leaks, silent failures
- **Built parallel analyzer from scratch** — Coroutine-scoped chunked processing with configurable concurrency
- **Designed extensible rule engine** — Registry pattern, graceful error handling per-rule, configurable thresholds
- **Created interactive learning experience** — Project-specific code smell detection + educational content + highlighted source snippets
- **Production-hardened API** — Auth-by-default, rate limiting, input validation, structured logging, CORS policy

---

## Role & Contribution

**Full-Stack Developer / Sole Architect** — Designed system architecture, implemented all backend modules and frontend components, defined data models, built analysis pipeline, created UI/UX for results dashboard and learning center, hardened security posture, wrote documentation and roadmap.

---

## Links & Artifacts

- **Repository:** [Add your GitHub URL]
- **Live Demo:** [Add if deployed]
- **Documentation:** `README.md`, `QUICKSTART.md`, `docs/ROADMAP_90D.md`, `BUG_FIX_SUMMARY.md`

---

## One-Liner for CV

> **CodeInsight Analyzer** — Full-stack Kotlin/React code intelligence platform with parallel AST analysis, 7-rule quality engine, interactive dependency graphs, AI explanations, and agent-aware remediation guidance. 30 security/quality bugs eliminated; production-ready auth, rate limiting, and observability.