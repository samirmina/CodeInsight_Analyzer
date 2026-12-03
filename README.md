# CodeInsight Analyzer (Java Port)

Spring Boot + Vaadin (server-side Java) port of CodeInsight Analyzer. The application analyzes a GitHub repository by cloning it into an isolated workspace, running static analysis, and displaying results in Vaadin.

**Live demo:** https://codeinsight-analyzer-java.onrender.com (Render free tier; service may spin down after idle and take a short cold start.)

## Stack

- Java 21, Spring Boot 3.5, Vaadin 24
- Maven
- PostgreSQL (Neon in production) + Flyway
- JGit + JavaParser
- Docker / Render

## Behavior

- Input: GitHub repository URL + optional ref.
- Every analysis run is treated as a new run.
- The cloned repository snapshot is archived and stored in Postgres table `repo_cache_entry`.
- Cache is storage-bounded: when projected size exceeds configured high watermark (default 80% of `codeinsight.cache.max-bytes`), oldest accessed entries are evicted until low watermark (default 70%).
- Database is used for repository cache/eviction management, not for storing analysis metadata/report history.

## Profiles

- `local` - local Postgres/docker-compose
- `production` - Render/Neon via env vars

## Run Locally

```bash
cp .env.example .env
docker compose up --build
```

App: `http://localhost:8080`

## Env Vars

| Name | Purpose |
|---|---|
| `DATABASE_URL` | JDBC URL |
| `DATABASE_USERNAME` | DB user |
| `DATABASE_PASSWORD` | DB password |
| `GITHUB_TOKEN` | Optional, for higher rate/private repos if configured |
| `REPO_CACHE_MAX_BYTES` | Max cache bytes |
| `REPO_CACHE_HIGH_WATERMARK_PERCENT` | Eviction trigger percent |
| `REPO_CACHE_EVICT_LOW_WATERMARK_PERCENT` | Eviction target percent |
| `ANALYSIS_WORKSPACE` | Temp workspace root |

## Tests

```bash
mvn test
```

## Notes

- Java files get AST/rule analysis (7 baseline rules ported). Other supported extensions are scanned for LOC/size metrics; rule depth is reported via confidence/notes.
- No secrets in code. Use env vars / Render secrets.
