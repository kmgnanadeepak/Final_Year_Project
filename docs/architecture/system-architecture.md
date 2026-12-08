# System architecture

Modular monolith: one Spring Boot application (feature packages) and one React SPA. Workers track active jobs in memory. Each finished single-file review is saved to its own local report file. See the [project and translation architecture](../../ARCHITECTURE.md).

```mermaid
flowchart LR
  Dev[Developer] --> UI[React SPA - Monaco editor :5173]
  UI -->|REST /api/v1 via Vite proxy| API[Spring Boot REST controllers :8080]
  API --> V[SourceValidator]
  V --> Q[Bounded review executor]
  Q --> P[ReviewPipeline]
  P --> JP[JavaParser AST]
  P --> SA[Static orchestrator: PMD + Checkstyle + AST checks]
  P --> CX[ContextExtractor]
  CX --> PB[PromptBuilder + SecretRedactor]
  PB --> AI[Spring AI ChatClient -> Gemini]
  AI --> RV[AiResponseValidator]
  SA --> M[FindingMerger]
  RV --> M
  M --> ST[Local report files]
  ST --> API
```

## Packages (`com.codereview`)
| Package | Responsibility |
|---|---|
| `config` | typed `app.*` properties, executors, CORS, rate-limit filter |
| `common` | enums, internal `Finding` model |
| `validation` | `SourceValidator` |
| `parser` | `JavaParserService` |
| `staticanalysis` | `StaticAnalyzer`, `PmdAnalyzer`, `CheckstyleAnalyzer`, `AstAnalyzer`, orchestrator |
| `context` | AST-aware context selection |
| `ai` | provider abstraction + `SpringAiProvider`, prompt builder, `SecretRedactor`, response validation |
| `review` | pipeline, `FindingMerger`, async job, in-memory `Review` model + `ReviewRepository`, DTOs, controllers |
| `report` | PDF export (JSON export is the report DTO) |
| `evaluation` | experiment runner, matching policy, in-memory results |
| `exception` | `ApiException`, centralised `GlobalExceptionHandler` |

## Review lifecycle
```mermaid
sequenceDiagram
  participant UI
  participant API
  participant Job as ReviewJobService (worker thread)
  participant Pipe as ReviewPipeline
  participant LLM
  UI->>API: POST /reviews (mode, externalAiConsent)
  API-->>UI: 202 + id
  API->>Job: execute on bounded pool
  Job->>Pipe: analyze()
  Pipe->>Pipe: parse, PMD/Checkstyle/AST, context
  Pipe->>LLM: structured prompt (redacted, fenced)
  LLM-->>Pipe: JSON
  Pipe->>Pipe: validate, enrich, merge, dedupe
  Job->>API: save terminal report and stage status atomically
  loop every second
    UI->>API: GET /reviews/{id}/status (real stages)
  end
  UI->>API: GET /reviews/{id} (+ export/json, export/pdf)
```

## Memory bounds
`app.review.max-stored` (20) finished reviews at most, each for `ttl-minutes` (60); the oldest finished review is evicted first and active reviews are never evicted. A review still active after `stale-after-minutes` is reported as failed when polled. Eviction affects the worker cache only. History retains all finished reports until deletion.
