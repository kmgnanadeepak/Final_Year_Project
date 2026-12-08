# Verfes verification report

Verified on Windows on December 8, 2026 using JDK 22.0.2 with the project's Java 21 compiler target, Maven 3.9.15, Node 22.18.0, npm 10.9.3 and headless Chrome. The starting point was the existing Verfes source in the shared project folder.

## Code Review

The existing single-file pipeline and saved-report screens remain available. The multi-file workspace accepts uploaded files, ZIPs, folders and public GitHub branches. The editor supports path-aware findings, selection, edits, guarded corrections and export. Project analysis can target a file, selected files, a package or the workspace.

- Submitted the two-file circular dependency sample through the running Spring Boot service. Static analysis completed with a cross-file cycle. Both file results were reused from cache on a repeat run. A browser test opened the cycle, selected its original lines and downloaded the project ZIP.
- Imported the public spring-guides/gs-rest-service repository from its main branch. Verfes resolved commit `331517b6d0d187f470523a4386d3ad915cdd5408` and retained 37 files. A browser test also imported the branch and opened GreetingController.java.
- Submitted the two-file NullableResult sample to the running service in AI-only and Hybrid modes using Gemini. Both jobs completed for both files. The AI-only response contained LLM findings. The Hybrid response included cross-file, hybrid and LLM findings.

## Saved history across restarts

The restart check submitted two different versions of Snapshot.java and recorded their complete reports. After restarting the backend it opened both entries through History, compared the returned reports to the originals, clicked a finding in each and checked its Monaco highlight. The newer entry appeared first. Every request made by the browser while reopening was a GET. After confirming deletion of the older review and restarting again, History showed only the other entry. The deleted ID returned 404.

A migration check copied an isolated legacy SQLite record to the local report format, compared all three saved records, repeated the migration and verified that the input database bytes were unchanged. Only the optional migration utility uses SQLite.

## Code Translator

- The offline JUnit matrix passed all 90 directed source/target combinations with a deterministic provider. It exercises planning, provider invocation, response parsing and target filename extensions. It also checks the ten same-language rejections.
- Ten live Gemini jobs with `gemini-flash-lite-latest` completed, returning 11 files. The directed pairs were Java to Python, Python to JavaScript, JavaScript to TypeScript, TypeScript to C, C to C++, C++ to C#, C# to Go, Go to Kotlin, Kotlin to Rust and Rust to Java. The Python input contained two related files. Every supported language appeared as both source and target.
- A browser test used a controlled two-file provider response to check translation display and ZIP download. Language selection and swapping were also exercised in Chrome.

## Commands and results

Run backend commands in `backend` and frontend commands in `frontend`.

- `mvn -B -ntp clean package` compiled the project, built the runnable Spring Boot JAR and passed 79 JUnit tests with zero skips or failures. These include source validation, PMD, Checkstyle, AST rules, partial review results, review lifecycle, archive handling, workspace isolation, project indexing, filename collision handling and translation planning.
- `npm ci --no-audit --no-fund` installed frontend dependencies from the lockfile. `npm run build` passed TypeScript compilation and produced a Vite production bundle.
- `npm test` passed 28 Vitest tests, including error states, AI availability and correction guards.
- `npm run e2e -- --workers=1` passed 10 Playwright tests with both servers running. The run set `VERFES_TEST_GITHUB=1`, `E2E_BROWSER_CHANNEL=chrome` and a local `E2E_BASE_URL` for the test frontend. Without the GitHub flag, the network-dependent test is skipped. For Playwright's bundled browser run `npx playwright install chromium` first.
- `node tests/acceptance/history-restart.cjs` runs the separate restart check against a temporary report directory. It requires the packaged JAR, the frontend dev server, and an installed Playwright browser or Chrome channel.

## Failures found during verification

An earlier browser run revealed a sample selector that depended on the encoding of a separator. The restart check also caught a saved-report highlight that could be lost when a finding was selected before Monaco finished loading. Both were corrected and the affected checks rerun. Earlier live translation attempts received HTTP 503 and HTTP 404 for other model choices. The successful live checks used the model named above. Existing installations can override their model through the backend environment.

## Limits of the evidence

The other 80 directed pairs ran against the offline provider. No generated program was compiled or executed and semantic equivalence was not assessed. Cross-file resolution is limited by available source, configured budgets and external dependencies. Runtime Spring wiring and reflection can require manual review. Only single-file history persists across restarts. Project workspaces and translation jobs are temporary. Browser testing used desktop Chrome on Windows. Other browsers, mobile layouts and very large production repositories were not independently exercised.
