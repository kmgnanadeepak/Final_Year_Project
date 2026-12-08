# REST API (`/api/v1`)

Interactive documentation: `/swagger-ui.html` on the backend (http://localhost:8080/swagger-ui.html). Errors use `{code, message, details[], timestamp}`; no stack traces. Local reviews require no account.

| Method | Path | Notes |
|---|---|---|
| POST | `/reviews` | `{fileName, language:"java", sourceCode, mode, externalAiConsent}`. **202** + `Location`. 400 validation / `AI_CONSENT_REQUIRED`, 413 too large, 415 wrong type, 429 rate limit, 503 `AI_NOT_CONFIGURED` / `SERVER_BUSY`. An identical in-flight submission returns the existing review (`deduplicated=true`). STATIC_ONLY needs neither consent nor key. |
| GET | `/reviews` | Finished reviews, newest first. Optional filename substring `q`, `status`, `mode`, `sort`, `dir`, zero-based `page` and `size`. |
| DELETE | `/reviews/{id}` | Remove one saved version (204). |
| DELETE | `/reviews` | Remove all finished reviews and return the deleted count. |
| GET | `/reviews/{id}/status` | real stages `DONE/ACTIVE/PENDING/SKIPPED` with durations |
| GET | `/reviews/{id}` | full report (404 `REVIEW_NOT_FOUND` when missing or deleted, 409 `REVIEW_NOT_READY` while running) |
| GET | `/reviews/{id}/issues` | optional `severity,category,source,q,sort` |
| GET | `/reviews/{id}/export/json` , `/export/pdf` | attachments |
| GET | `/health`, `/system/capabilities` | liveness; analyzers, AI availability, limits, notices |
| GET | `/evaluation/experiments[/{id}]`, `/evaluation/status` | in-memory results of this server run |
| POST | `/evaluation/experiments` | `{name,repeats,modes,externalAiConsent}`; **202**, background run; 409 if running; disabled by `app.evaluation.enabled=false` |
| PATCH | `/evaluation/experiments/{id}/rubric` | manual human scores |

## Project workspaces and translation jobs

- `POST /workspaces` accepts a name and relative path/content pairs. `PUT /workspaces/{id}` replaces the snapshot. Read or remove a workspace with GET or DELETE on its ID.
- `POST /workspaces/zip` accepts a multipart file. `POST /workspaces/github/info` loads public repository branches. `POST /workspaces/github` imports the chosen branch. `POST /workspaces/export` returns a ZIP of the submitted files.
- `POST /project-reviews` accepts a workspace ID, selected paths and review mode. Poll `GET /project-reviews/{id}` for progress, file outcomes and path-qualified findings. DELETE requests cancellation.
- `GET /translations/languages` lists language identifiers. `POST /translations` accepts a target language and source files. Poll `GET /translations/{id}` for translated files, warnings and failures. DELETE requests cancellation.
