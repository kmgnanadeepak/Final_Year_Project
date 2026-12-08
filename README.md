# Verfes

## AI-Powered Multi-File Code Analysis and Cross-Language Code Transformation Using Large Language Models

Verfes runs locally. **Code Review** examines Java source with PMD, Checkstyle and JavaParser. Project review resolves relationships among uploaded classes and attaches findings to relative paths and line ranges. **Code Translator** uses Gemini through Spring AI for single-file and related-file translation. Neither workflow builds or executes the submitted program.

## Run locally

Install JDK 21 or later, Maven 3.9+, Node.js 20.19+ or 22.12+, and npm. Extract the complete ZIP before starting. The first build downloads dependencies.

1. Optionally copy `.env.example` to `.env` in the project root. Set `GEMINI_API_KEY` and choose a Gemini model available to your account with `AI_MODEL`. Keep the key on the backend. Static review and project imports work without a Gemini key.
2. In one terminal run the backend.

   ```sh
   cd backend
   mvn spring-boot:run
   ```

3. In another terminal run the frontend.

   ```sh
   cd frontend
   npm ci
   npm run dev
   ```

4. Open [Verfes](http://localhost:5173). On Windows, use `npm.cmd` if PowerShell blocks npm scripts. Stop each terminal with Ctrl+C. Swagger UI is available at [localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).

## Code Review

- **Single File** — paste Java into Monaco, upload or drop a file, or load a bundled sample. Choose Static only, AI only or Hybrid and click **Analyze code**. Single-file reports, source and original findings can be reopened through **Review history** and exported as JSON or PDF.
- **Multiple Files** — add related files together or load a project sample. Folder upload or ZIP preserves relative paths when different packages contain the same filename. Use the explorer to add, rename, select or delete files. Closing a tab keeps its contents in the workspace.
- **ZIP Project** — upload a ZIP or open a folder. Verfes keeps supported text files and counts excluded entries. Configuration and build files supply context about project layout. No Maven or Gradle task runs.
- **GitHub Repository** — enter a public github.com repository URL, load branches, select one and import. The backend downloads a commit-pinned archive. Import requires network access to GitHub. An optional `GITHUB_TOKEN` increases API quota.

Use **Analyze file**, **Analyze selected**, a folder's ▷ button, or **Analyze project**. These analyze the current edited sources. Expand a project finding to open its file and highlight the affected lines. Related-file links open the referenced declarations' files. Review the suggested replacement before applying it. Reanalyze after editing. Download individual files, selected files or the accepted project contents as a ZIP.

Static only runs locally. AI only and Hybrid send source excerpts and selected project context to Gemini after best-effort secret redaction. Review source before choosing an AI mode. Unresolved symbols, parse errors and unavailable dependencies can limit findings. A successful review is not a compiler or correctness guarantee.

## Code Translator

Select the source and target from Java, Python, JavaScript, TypeScript, C, C++, C#, Go, Kotlin and Rust. All 90 distinct directed pairs share one pipeline. Paste code, load a sample, upload source files or a ZIP, or import files with **From Code Review**. Correct the inferred source language when needed, particularly for C/C++ headers. Select a current file, selected files or all eligible files, then translate.

The translator sends selected sources to Gemini. Results include editable target files, proposed filenames, dependencies, warnings and behavioral differences. Swap languages to start a reverse translation, then explicitly submit. Download individual output or a ZIP. Review and test generated code in your own environment. Third-party framework APIs and behavioral equivalence require manual assessment.

## Storage, configuration and limits

Workspaces and project/translation jobs are local, bounded and transient. Download project edits before closing or refreshing the browser. Completed single-file reports persist in `~/.verfes/reports`. To bring forward reviews from an earlier SQLite installation, run `python scripts/migrate_history.py` once with Python 3; optional arguments specify the old database and new report directory. This reads the old database without modifying it. Running Verfes itself requires no database or Python installation.

Backend settings are in `backend/src/main/resources/application.yml`. Configure `BACKEND_PORT`, `CORS_ALLOWED_ORIGINS`, `VERFES_HISTORY_DIR`, and optional `GITHUB_TOKEN` through the backend environment. If the backend port changes, set `VITE_BACKEND_URL` in the frontend terminal before starting Vite.

Default workspace limits are 500 files, 256 KiB per file, 8 MiB total uncompressed, 16 MiB compressed, eight workspaces and 60 idle minutes. Set Spring properties under `app.workspace` to tune them. The browser also bounds upload selections. Translation allows up to 100 files per job and 14,000 characters per file by default. Review jobs cap retained findings and report unresolved references separately.

## Troubleshooting and verification

- **Cannot reach backend** — open `http://127.0.0.1:8080/api/v1/health` and check the backend terminal.
- **Gemini unavailable** — check the server-side key, model access, quota and network, then restart the backend. Errors and partial outputs appear in the job. Static analysis remains available.
- **Archive rejected** — exclude build outputs and large binaries, check relative paths, and split large projects. Imports reject unsafe paths, links and archives exceeding configured limits.
- **GitHub import fails** — confirm the repository is public, the branch exists and anonymous quota is available.
- Run `mvn clean package` from backend and `npm test` and `npm run build` from frontend. Full-stack browser tests use `npm run e2e` with both servers running and a Playwright browser installed.

See [architecture](ARCHITECTURE.md) and the [verification report](VERIFICATION_REPORT.md).
