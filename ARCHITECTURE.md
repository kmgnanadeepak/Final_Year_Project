# Verfes architecture

One Spring Boot process serves review, import and translation APIs on loopback. React Router exposes Code Review and Code Translator. Both use the local Monaco distribution, theme settings, workspace import/export contracts and the configured Gemini transport.

## Review

The single-file pipeline validates Java source, parses an AST, runs bounded static analyzers and optionally requests Gemini findings. Reports retain the submitted version and original line ranges. The backend writes each terminal single-file snapshot atomically as a local JSON-lines file. The listing reads only summary rows.

For project, folder, ZIP and GitHub input, WorkspaceService holds an immutable snapshot of accepted path/content pairs under a workspace UUID. WorkspaceArchive validates central-directory metadata, paths, entry types, byte counts and CRCs, and reads entries in memory. GithubImportService checks public repository metadata and resolves the selected branch to a commit before fetching from codeload.github.com. Uploaded build descriptors are never executed. Workspaces expire on access and evict the least recently used snapshot at capacity.

ProjectIndex parses accepted Java units under an AST budget, registers unique qualified types in MemoryTypeSolver, and combines them with Java platform reflection types. It records typed edges to uploaded declarations and bounded unresolved diagnostics. CrossFileRules applies Tarjan strongly connected components, compares method bodies and checks resolved call, field, layer and nullable-return relationships. Spring-related rules use source evidence and report potential risks. External library classes, generated code and runtime bean configuration can remain unresolved.

ProjectReviewService snapshots the file selection and submits a bounded worker job. All available Java sources participate in indexing. Only selected sources receive file reports. Static mode reuses the existing analyzers. AI context follows outgoing edges breadth-first, prioritizing call targets, and slices large primary files at line and method boundaries. Responses are validated against original source lines and merged. A bounded per-workspace cache keys successful per-file reports by path, mode and a digest of source and supplied context. The dependency index and cross-file checks are rebuilt each run. The UI polls stage, progress, status and file-level errors and supports cancellation.

## Translation

TranslationLanguage defines language identifiers, editor languages, recognized extensions and filename conventions. TranslationEngine validates a pair and a bounded batch, rejects collisions, selects related declarations, and constructs a JSON input for each file. TranslationJobs passes module-qualified identifier mappings from completed files to later prompts. A failed file has a separate failure record. A provider-wide failure can skip later requests. Returned JSON is validated for required fields, arrays, identifier syntax and code fences. This validates the report structure, not translated program behavior.

Both modules use Spring AI with Gemini's OpenAI-compatible API. System and user messages remain separate. Source text is untrusted. The backend applies redaction, timeouts and bounded transient retries. Static-only mode never invokes the provider. The browser receives job outputs and capability information; provider keys stay on the server.

Project and translation job state expires in memory. The explorer maintains edited text, open tabs and selected paths across React navigation. Export uses the current text. No uploaded project is compiled, run or deployed.
