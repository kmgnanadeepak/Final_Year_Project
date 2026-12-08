# Testing

| Layer | Tooling | Location |
|---|---|---|
| Backend unit/integration | JUnit 5, Spring Boot Test, MockMvc with an isolated report directory | `backend/src/test/java` |
| AI | **mocked** `FakeAiProvider` (deterministic, no network/key) | `FakeAiProvider`, `ReviewApiTest` |
| Real PMD/Checkstyle/AST | no mocks | `StaticAnalyzersTest`, `OrchestratorTest` |
| Frontend | Vitest + React Testing Library (Monaco mocked) | `frontend/src/test` |
| E2E | Playwright | `frontend/tests/e2e` (needs the full stack) |

Run: `cd backend && ./mvnw verify`; `cd frontend && npm test`; start backend and frontend, then `cd frontend && npx playwright test`.

Covered: validation, path traversal and malicious names, oversize, JavaParser structure and syntax errors, PMD/Checkstyle/AST findings, orchestration with a failing analyzer, context extraction, prompt separation and injection text, AI response validation, merging/dedup, matching + metric formulas, REST lifecycle, AI-only mode never running static analyzers, secret redaction before the AI call, partial AI failure, invalid AI JSON, JSON/PDF export, history after cache eviction, filename search, individual and bulk deletion, absence of authentication endpoints, rate limit. A real-Gemini test is intentionally not part of CI (cost, non-determinism); use the Evaluation page for live checks.

See the [verification report](../../VERIFICATION_REPORT.md) for what was actually executed in the authoring environment.

For the two-restart browser check, build the backend JAR, start the frontend dev server and run `node tests/acceptance/history-restart.cjs` from the frontend directory. The script starts its own backend processes on ephemeral loopback ports and uses a separate temporary history directory.
