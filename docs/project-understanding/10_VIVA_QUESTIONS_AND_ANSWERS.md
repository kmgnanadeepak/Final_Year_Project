# Viva Questions and Answers

**Project:** Verfes - AI-Powered Code Review Platform  
**Date:** December 8, 2026  
**Presentation Date:** December 9, 2026

---

## Beginner Questions

### Q1: Why did you choose this project?

**Answer:** I chose this project because it addresses a real-world problem in software development - the time-consuming nature of code review and the limitations of existing tools. It combines my interest in software engineering with AI/ML, allowing me to learn about static analysis, AI integration, and modern web development. The project has practical value for developers and demonstrates how hybrid approaches can improve upon traditional methods.

---

### Q2: What is innovative about your project?

**Answer:** The key innovation is the hybrid analysis architecture that combines rule-based static analysis (PMD, Checkstyle, JavaParser) with AI semantic understanding (Google Gemini). Unlike traditional tools that are either rule-based or AI-based, Verfes merges findings from both sources, validates AI responses against actual source code, and implements cross-file dependency analysis to detect issues that single-file analysis would miss. The project also includes structured AI response validation and identifier mapping for consistent multi-language translation.

---

### Q3: Why is this not simply a wrapper around Gemini?

**Answer:** Verfes is much more than a wrapper around Gemini. First, it implements comprehensive static analysis with three different tools (PMD, Checkstyle, JavaParser) that work completely offline. Second, it builds a symbol table and dependency graph for cross-file analysis, detecting issues like circular dependencies and layer violations. Third, it validates all AI responses against the actual source code to prevent hallucinations. Fourth, it implements a complete workflow with file management, workspace handling, and report generation. The AI is one component of a larger system, not the entire system.

---

### Q4: Which AI model are you using?

**Answer:** The project uses Google Gemini, specifically the `gemini-flash-lite-latest` model by default. This is configurable via the `AI_MODEL` environment variable. We communicate with Gemini using Spring AI's OpenAI-compatible client library, connecting to Gemini's OpenAI-compatible endpoint at `https://generativelanguage.googleapis.com/v1beta/openai/chat/completions`.

---

### Q5: Where does the API key come from?

**Answer:** The API key is read from the `GEMINI_API_KEY` environment variable, or from a `.env` file in the project root or backend directory. The application does not have any hardcoded API keys. During the verification phase, a temporary API key was used and AI analysis worked successfully. Currently, no API key is configured, so AI features are unavailable. Static analysis works completely offline without any API key.

---

### Q6: Did you train your own AI model?

**Answer:** No, I did not train any AI model. The project uses Google Gemini, which is a pretrained large language model provided by Google. We integrate with it via API calls. The project focuses on how to effectively integrate, validate, and combine AI results with traditional static analysis, not on training models.

---

### Q7: Why did you choose Spring Boot?

**Answer:** I chose Spring Boot because it's a widely-used enterprise Java framework that provides excellent support for building REST APIs, dependency injection, and configuration management. It integrates well with the static analysis tools (PMD, Checkstyle, JavaParser) which are Java-based. Spring Boot's annotation-based configuration makes the code clean and maintainable. It also has excellent support for async processing with thread pools, which is essential for long-running analysis tasks.

---

### Q8: What is Spring AI?

**Answer:** Spring AI is a Spring framework project that provides abstractions for integrating AI services into Spring applications. It offers a consistent API for working with different AI providers, handles HTTP communication, prompt management, and response parsing. In this project, we use Spring AI's OpenAI client library to communicate with Google Gemini's OpenAI-compatible endpoint. This allows us to switch AI providers or models by changing configuration rather than rewriting code.

---

### Q9: What is static analysis?

**Answer:** Static analysis is the process of analyzing source code without executing it. It examines code for potential errors, vulnerabilities, and violations of coding standards. Static analysis tools parse the code, build Abstract Syntax Trees (ASTs), and apply rules or patterns to detect issues. Advantages include catching bugs early, ensuring code quality, and being fast and automated. Limitations include false positives, inability to detect runtime-only issues, and lack of semantic understanding.

---

### Q10: What is dynamic analysis?

**Answer:** Dynamic analysis involves executing the code and analyzing its behavior during runtime. It can detect issues like memory leaks, performance bottlenecks, and runtime errors that static analysis might miss. Verfes does NOT implement dynamic analysis - it only performs static analysis and AI-based semantic analysis.

---

### Q11: What is an Abstract Syntax Tree (AST)?

**Answer:** An Abstract Syntax Tree is a tree representation of the syntactic structure of source code. Each node in the tree represents a construct in the source code, such as a method call, variable declaration, or control flow statement. Unlike a parse tree which includes every grammatical detail, an AST abstracts away unnecessary details to focus on the essential structure. In Verfes, we use JavaParser to build ASTs and then traverse them to detect specific patterns like division by zero or string comparison with ==.

---

### Q12: What is PMD?

**Answer:** PMD is a static code analysis tool for Java (and other languages). It finds common programming flaws like unused variables, empty catch blocks, unnecessary object creation, and potential bugs. PMD uses rule-based analysis with predefined rule sets. In Verfes, we use PMD 7.7.0 with a custom rule set focused on error-prone code, best practices, performance, and security issues.

---

### Q13: What is Checkstyle?

**Answer:** Checkstyle is a static code analysis tool for checking Java coding standards and conventions. It focuses on style issues like naming conventions, indentation, file organization, and Javadoc comments. In Verfes, we use Checkstyle 10.21.0 with a custom configuration to check naming, imports, method length, and class design. Checkstyle findings are never classified as runtime bugs since they're style issues.

---

### Q14: What is JavaParser?

**Answer:** JavaParser is a Java library that can parse Java source code and build Abstract Syntax Trees. It provides programmatic access to the code structure, allowing us to analyze and manipulate Java code. In Verfes, we use JavaParser 3.26.2 for two purposes: (1) to parse code and extract structural information, and (2) to implement custom AST-based rules via the AstAnalyzer class that detects patterns like division by zero and string identity comparison.

---

### Q15: Why are multiple analysis tools required?

**Answer:** Different tools have different strengths and detect different types of issues. PMD is excellent for rule-based bug detection, Checkstyle excels at style checking, and JavaParser allows us to implement custom AST-based rules that neither PMD nor Checkstyle cover. Using multiple tools provides more comprehensive coverage than any single tool. Additionally, the hybrid approach combining static tools with AI gives us both deterministic rule-based analysis and semantic understanding.

---

### Q16: What is Hybrid analysis?

**Answer:** Hybrid analysis is a mode in Verfes that combines static analysis and AI analysis. In this mode, static analysis runs first using PMD, Checkstyle, and JavaParser. The static findings are then provided as context to the AI along with the source code. The AI performs its own analysis, validates or adds to the static findings, and detects issues that static tools missed. The results are merged, deduplicated, and presented to the user with clear provenance (which tool found which issue).

---

### Q17: Which algorithms have you implemented?

**Answer:** I implemented several algorithms: AST traversal and pattern matching for custom rules, rule-based pattern matching via PMD and Checkstyle, regex-based secret detection, SHA-256 hashing for deduplication, Jaccard similarity for finding deduplication, recursive directory traversal for file processing, breadth-first search on call graphs for context extraction, and Tarjan's strongly connected components algorithm for cycle detection. I also implemented structured prompt engineering for AI interaction and exponential backoff retry for transient failures.

---

### Q18: How are duplicate issues removed?

**Answer:** Duplicate issues are removed using a combination of techniques. First, we calculate a SHA-256 hash of the source code to prevent analyzing identical code multiple times. Second, for findings from different tools, we use Jaccard similarity coefficient to compare descriptions. If two findings have overlapping line ranges and similar descriptions (similarity above a threshold), they are considered duplicates. We keep one finding, preferring the static analyzer's version. The deduplication logic is in the FindingMerger class.

---

### Q19: How are logical errors detected?

**Answer:** Logical errors are detected primarily by the AI in AI-only and hybrid modes. The AI analyzes the code semantically to understand the logic and identify issues like incorrect conditionals, off-by-one errors, wrong operator usage, and semantic bugs. The custom AST analyzer also detects some logical patterns like division by zero and string comparison with ==, but these are rule-based rather than truly semantic. Static tools like PMD can detect some logical patterns but are limited to predefined rules.

---

### Q20: How is code translated between languages?

**Answer:** Code translation is entirely AI-based. When a user selects source and target languages and uploads code, the system redacts secrets, builds an input JSON with the source code, identifier map from previous files, and related module declarations, and sends this to Gemini with a translation-specific prompt. The AI returns translated code along with metadata about changes, dependencies, unsupported constructs, behavioral differences, and warnings. We validate the response structure and propagate identifier mappings across files to maintain consistency. The translation does NOT use traditional compiler or transpiler techniques - it's purely AI-based.

---

### Q21: How do you verify translated code correctness?

**Answer:** We do NOT verify translated code correctness. The application does not compile or execute the translated code. The AI provides metadata about behavioral differences, unsupported constructs, and limitations, but functional equivalence is not guaranteed. Users must manually review, compile, test, and verify the translated code in their own environment. This is a known limitation of the current implementation.

---

### Q22: How does repository analysis work?

**Answer:** Repository analysis works by first creating a workspace from uploaded files, a ZIP archive, or a GitHub repository import. We then build a ProjectIndex by parsing all Java files with JavaParser and using its symbol resolution to create a symbol table and call graph. We track type ownership, method calls, and build edges between types. CrossFileRules then runs on this dependency graph to detect issues like circular dependencies (using Tarjan's SCC algorithm), duplicate method bodies, and architectural violations. Users can analyze individual files, selected files, or the entire project.

---

### Q23: How is cross-file context collected?

**Answer:** Cross-file context is collected using the ProjectIndex and ContextExtractor. When analyzing a file, we use breadth-first search on the call graph starting from the current method or class. We traverse direct callees first, then indirect callees, collecting related declarations, method signatures, and type information. We stay within a token budget (24,000 characters for context) to avoid exceeding AI limits. The context is bundled and sent to the AI along with the source code.

---

### Q24: What happens when the AI API fails?

**Answer:** When the AI API fails, the system handles it gracefully based on the analysis mode. In AI-only mode, if AI fails, the review status is FAILED. In hybrid mode, if AI fails but static analysis succeeds, the status is PARTIALLY_COMPLETED and static findings are still returned. If both fail, the status is FAILED. We classify different types of failures (rate limit, timeout, unavailable, invalid API key) and provide clear error messages. We also implement retry logic with exponential backoff for transient failures.

---

### Q25: Can the project work offline?

**Answer:** Yes, the project can work offline for static analysis features. PMD, Checkstyle, and JavaParser all run completely offline without requiring internet access or API keys. Single-file static analysis, multi-file static analysis, and cross-file analysis all work offline. However, AI-based features (AI-only mode, hybrid mode, and translation) require internet access to communicate with the Gemini API and require a valid API key.

---

### Q26: What data is shared with the AI provider?

**Answer:** When AI analysis is used, the following data is shared with Google Gemini: the source code (with best-effort secret redaction), code context including related declarations and method signatures, static analysis findings (in hybrid mode), and the file name. We apply best-effort secret redaction using pattern matching before sending, but this is not guaranteed to catch all secrets. Users must review code before choosing AI modes and should avoid analyzing code with real credentials.

---

### Q27: How do you prevent AI hallucinations?

**Answer:** We prevent AI hallucinations through response validation. The AiResponseValidator parses the AI's JSON response and validates: (1) the JSON structure is correct, (2) all required fields are present, (3) line numbers are within the actual source range, (4) code snippets match the actual source code at those lines, and (5) categories and severities are valid. Invalid items are rejected rather than guessed at. This ensures we only present findings that are grounded in the actual source code.

---

### Q28: How do you protect API credentials?

**Answer:** API credentials are protected by: (1) never hardcoding them in source code, (2) reading them from environment variables or .env files, (3) never exposing them to the frontend, (4) never logging or printing them, and (5) validating that the key is not a placeholder value before use. The .env file is also excluded from git via .gitignore to prevent accidental commits.

---

### Q29: How is your project different from SonarQube?

**Answer:** SonarQube is primarily a rule-based static analysis tool with some AI features added recently. Verfes differs by: (1) having a more explicit hybrid architecture that combines static and AI analysis at the finding level, (2) implementing cross-file dependency analysis with cycle detection, (3) validating AI responses against source code, (4) providing code translation between 10 languages, (5) being designed as a local-first tool with educational focus, and (6) being simpler and more lightweight without requiring a database or complex setup.

---

### Q30: How is your project different from GitHub Copilot?

**Answer:** GitHub Copilot is primarily an AI-powered autocomplete and code suggestion tool that works in the IDE. Verfes is a comprehensive code review and analysis platform that: (1) provides structured analysis reports rather than inline suggestions, (2) combines static analysis with AI, (3) analyzes entire projects with cross-file understanding, (4) validates AI responses, (5) translates code between languages, and (6) works as a standalone web application rather than an IDE extension. They serve different purposes - Copilot for writing code, Verfes for reviewing code.

---

### Q31: What are your actual contributions?

**Answer:** My contributions include: designing and implementing the hybrid analysis architecture that merges static and AI findings, implementing the ProjectIndex for cross-file symbol resolution and dependency graph construction, implementing custom AST-based rules in the AstAnalyzer, designing the AI response validation system to prevent hallucinations, implementing the translation engine with identifier mapping for consistency, building the complete React frontend with Monaco Editor integration, and creating the evaluation framework for comparing analysis modes. I also integrated multiple static analysis tools (PMD, Checkstyle, JavaParser) and implemented file workspace management with ZIP and GitHub import capabilities.

---

### Q32: What are the current limitations?

**Answer:** Current limitations include: static analysis is Java-only (PMD, Checkstyle, JavaParser don't support other languages in this implementation), no code execution or verification (can't detect runtime errors), translation correctness is not guaranteed (users must manually test), AI features require a Gemini API key (not currently configured), no database (limited persistence with in-memory storage), no user authentication (single-user only), no collaboration features, no IDE integration, and best-effort secret redaction (not guaranteed to catch all secrets). These are design trade-offs prioritizing simplicity and educational value.

---

## Intermediate Questions

### Q33: How does the prompt engineering work?

**Answer:** Prompt engineering is implemented in the PromptBuilder class. We construct two separate prompts: a system prompt that defines the AI's role and instructions, and a user prompt that contains the source code, context, and analysis mode. The system prompt includes instructions about output format (JSON), security (treat input as untrusted), and task requirements. The user prompt includes the redacted source code, context bundle with related declarations, static findings (in hybrid mode), and analysis mode. We use nonce-based fencing to prevent prompt injection attacks. Prompts are versioned (currently v1) for reproducibility.

---

### Q34: What is the difference between STATIC_ONLY, AI_ONLY, and HYBRID modes?

**Answer:** STATIC_ONLY mode runs only PMD, Checkstyle, and JavaParser - no AI is used. It works completely offline and is the fastest mode. AI_ONLY mode skips static analysis and only uses the AI for semantic analysis. It requires an API key and internet access. HYBRID mode runs static analysis first, then provides the static findings as context to the AI, and merges both sets of results. It provides the most comprehensive coverage but requires an API key and takes longer. The status decision logic differs: STATIC_ONLY can fail if parsing fails with no findings, AI_ONLY fails if AI fails, HYBRID can be PARTIALLY_COMPLETED if only one succeeds.

---

### Q35: How do you handle large files?

**Answer:** Large files are handled through size limits and chunking. We have configured limits: max 200,000 characters, 256 KB, 5,000 lines per file. For AI analysis, if a file exceeds 14,000 characters, we chunk it at method boundaries. Each chunk is analyzed separately with related context, and results are merged. The context is also limited to 24,000 characters. If a file exceeds the overall limits, it's rejected with an error message. This ensures we stay within AI token limits and prevent memory issues.

---

### Q36: How does the workspace management work?

**Answer:** Workspace management is implemented by WorkspaceService using an in-memory LRU cache. Workspaces store path/content pairs for uploaded files. We support creating workspaces from JSON, individual files, multiple files, ZIP archives, and GitHub repositories. Workspaces have limits: max 8 workspaces, 500 files per workspace, 8 MB total uncompressed, 16 MB compressed. Workspaces expire after 60 minutes of idle time. WorkspaceArchive validates ZIP entries for path traversal attacks, size limits, and file types. GithubImportService fetches repository metadata, resolves branches to commits, and downloads archives from GitHub's codeload service.

---

### Q37: How does the GitHub import work?

**Answer:** GitHub import works by first calling the GitHub API to fetch repository metadata and list available branches. The user selects a branch, and we resolve it to a specific commit SHA. We then download a ZIP archive from GitHub's codeload service at `https://codeload.github.com/{owner}/{repo}/zip/{commit}`. This archive is extracted and processed like any other ZIP upload. An optional GITHUB_TOKEN can be provided for higher API quota, but it works for public repositories without authentication.

---

### Q38: What is the FindingMerger and how does it work?

**Answer:** The FindingMerger is responsible for merging findings from different sources (static analyzers and AI) and deduplicating them. It first collects all findings, then uses Jaccard similarity to compare descriptions and line ranges. If findings overlap significantly (similarity above threshold), they're considered duplicates. We keep one finding, preferring static analyzer versions when available. Findings are assigned a source (JAVAPARSER, PMD, CHECKSTYLE, LLM, HYBRID, CROSS_FILE) to indicate their origin. In hybrid mode, findings from both sources are marked as HYBRID.

---

### Q39: How do you validate the AI response?

**Answer:** AI response validation is implemented in AiResponseValidator. We first extract JSON from the response (handling code fences). We then parse the JSON and validate: (1) it must be an array, (2) each item must have required fields (title, line, category, severity, explanation), (3) line numbers must be within the actual source range, (4) code snippets must match the actual source at those lines, (5) categories and severities must be valid enum values. Invalid items are rejected - we never fabricate data. Validated findings are returned as ValidatedAiResponse.

---

### Q40: What is the difference between PMD, Checkstyle, and JavaParser in your project?

**Answer:** PMD is used for rule-based detection of error-prone code, best practices, performance issues, and security vulnerabilities. It has a comprehensive rule set and we use a curated subset. Checkstyle is used for style and convention checking - naming conventions, import statements, method length, class design, and Javadoc. Checkstyle findings are never classified as runtime bugs since they're style issues. JavaParser is used in two ways: JavaParserService parses code and extracts structural information, and AstAnalyzer uses JavaParser's AST to implement custom rules like division by zero, string identity comparison, and hardcoded secrets that the other tools don't cover.

---

### Q41: How does the secret redaction work?

**Answer:** Secret redaction is implemented in SecretRedactor using regex pattern matching. We scan the source code for variable names that match the pattern `(?i).*(password|passwd|pwd|secret|api_?key|access_?key|token).*`. If a variable matches this pattern and is assigned a string literal value, we replace that value with a placeholder (typically "[REDACTED]"). We return the redacted source and a count of how many secrets were redacted. This is best-effort - it may miss obfuscated names or non-string literal assignments.

---

### Q42: What is Tarjan's algorithm and why did you use it?

**Answer:** Tarjan's algorithm is used to find strongly connected components (SCCs) in a directed graph. An SCC is a set of nodes where each node is reachable from every other node in the set. In a dependency graph, an SCC with more than one node indicates a circular dependency. I used it because it's an efficient linear-time algorithm (O(V+E)) that finds all cycles in a single pass. It's implemented in CrossFileRules to detect circular dependencies between classes, which is a significant architectural issue.

---

### Q43: How does the translation identifier mapping work?

**Answer:** Identifier mapping is used to maintain consistency across multiple file translations. When translating multiple files, we maintain an identifierMap that maps source language identifiers (class names, method names, variable names) to target language identifiers. For each file, we pass the accumulated identifierMap from previous files to the AI. The AI uses this map to ensure consistent naming across files. After each file is translated, we update the identifierMap with new mappings and pass it to the next file. This ensures that if a class is called "UserService" in Java, it's consistently named something like "user_service" across all Python files.

---

### Q44: How do you handle concurrent requests?

**Answer:** Concurrent requests are handled using thread pools configured in AsyncConfig. We have separate thread pools for different types of tasks: aiExecutor for AI analysis, reviewExecutor for review jobs, projectExecutor for project reviews, and translationExecutor for translation jobs. Each thread pool has a bounded queue capacity. When a request comes in, it's submitted to the appropriate thread pool. If the pool is full, requests wait in the queue. This prevents resource exhaustion and provides isolation between different types of tasks.

---

### Q45: What is the purpose of the nonce in prompts?

**Answer:** The nonce (number used once) in prompts is a security measure to prevent prompt injection attacks. By including a unique random value in the prompt and expecting it in the response, we can ensure that the AI is actually responding to our specific prompt rather than being influenced by injected instructions from the source code. This is part of treating the source code as untrusted data and preventing it from manipulating the AI's behavior.

---

### Q46: How does the review history work?

**Answer:** Review history is implemented by ReviewHistory. Single-file reviews are saved as JSON files in the `~/.verfes/reports` directory (configurable). Each review is saved as a JSON line containing the review ID, metadata, source code, and findings. The history listing reads only summary rows from these files for efficiency. When a user opens a specific review, we load the complete data from the file. Project workspaces and translation jobs are not persisted - they're in-memory only and lost on restart. A migration utility exists to convert from an older SQLite-based system to the current file-based format.

---

### Q47: What is the evaluation framework?

**Answer:** The evaluation framework is designed for academic comparison of different analysis modes. It allows running controlled experiments where the same code is analyzed using STATIC_ONLY, AI_ONLY, and HYBRID modes against a ground-truth dataset. The framework counts true positives, false positives, and false negatives, then calculates precision, recall, and F1 scores. It also supports manual rubric scoring where a human evaluator can rate the quality of AI explanations and corrections. This helps demonstrate the effectiveness of the hybrid approach.

---

### Q48: How do you ensure the AI doesn't execute code?

**Answer:** We ensure the AI doesn't execute code by: (1) explicitly instructing it in the system prompt not to execute or compile code, (2) providing only source code as text, not an executable environment, (3) validating that the response contains only analysis findings, not execution results, and (4) never providing build tools, runtime environments, or execution capabilities to the AI. The AI is used purely for text analysis and code generation, not execution.

---

### Q49: What is the difference between Spring AI and directly calling the Gemini API?

**Answer:** Spring AI provides an abstraction layer over direct API calls. It handles HTTP communication, request/response parsing, retry logic, error classification, and provides a consistent API across different AI providers. Using Spring AI allows us to switch AI providers or models by changing configuration rather than rewriting HTTP client code. It also integrates nicely with Spring Boot's dependency injection and configuration management. Direct API calls would require us to implement all this infrastructure ourselves.

---

### Q50: How does the React Query state management work?

**Answer:** React Query is used for server state management. It provides hooks like `useQuery` and `useMutation` for data fetching and mutations. We configure the QueryClient with retry logic (max 2 attempts for non-4xx errors), no refetch on window focus, and a 5-second stale time. React Query automatically caches responses, handles loading/error states, and provides background refetching. We use it for all API calls - reviews, capabilities, health, evaluation, and translation jobs. This provides a better developer experience than manual fetch calls with useState/useEffect.

---

## Advanced Questions

### Q51: Explain the complete data flow for a hybrid analysis request.

**Answer:** For a hybrid analysis request: (1) User submits code via the frontend, (2) Frontend POSTs to /api/v1/reviews with mode HYBRID, (3) ReviewController receives request and calls ReviewService.submit(), (4) ReviewService validates source, checks AI availability and consent, calculates SHA-256 hash, checks for duplicates, creates Review entity, saves to repository, and submits to ThreadPoolTaskExecutor, (5) ReviewJobService.run() marks review as PROCESSING and calls ReviewPipeline.analyze(), (6) ReviewPipeline executes stages: PARSE (JavaParserService), STATIC (StaticAnalysisOrchestrator runs PMD, Checkstyle, AstAnalyzer in parallel), CONTEXT (ContextExtractor builds context including static findings), REDACT (SecretRedactor), AI (AiAnalysisService calls Gemini with context), VALIDATE_AI (AiResponseValidator validates response), MERGE (FindingMerger merges static and AI findings), REPORT (generates final report), (7) ReviewStateService.complete() saves results, (8) Frontend polls status until COMPLETED, (9) Frontend loads detail and displays results.

---

### Q52: How does the ProjectIndex symbol resolution work?

**Answer:** ProjectIndex uses JavaParser's symbol resolution framework. We create a JavaSymbolSolver and configure it with three type solvers: ReflectionTypeSolver for JDK types, MemoryTypeSolver for project types (types defined in the uploaded files), and a combined solver. We parse all Java files with JavaParser and inject the CompilationUnits into the symbol solver. We register type declarations in MemoryTypeSolver so they can be resolved across files. The symbol solver can then resolve method calls, field accesses, and type references across the entire project. We build an edge graph tracking TYPE edges (extends/implements) and CALL edges (method calls). This allows us to understand which types call which methods, enabling cross-file analysis.

---

### Q53: What are the specific cross-file rules you implemented?

**Answer:** I implemented several cross-file rules in CrossFileRules: (1) Dependency cycles using Tarjan's SCC to detect circular dependencies between classes, (2) Duplicate bodies to detect identical method bodies in different files, (3) CALL_ARITY to detect when method calls have wrong argument counts, (4) INJECTION_TARGET to detect when a concrete injected type lacks @Component or similar annotation, (5) LAYER_BYPASS to detect when a Controller directly depends on a Repository (skipping Service layer), (6) ENTITY_RESPONSE to detect when a Controller returns an entity type instead of a DTO, (7) NULL_CONTRACT to detect potential null pointer dereferences from nullable return values, (8) SILENT_CALL_FAILURE to detect when declared exceptions might be silently caught, (9) WRITE_BOUNDARY to detect multiple repository writes without @Transactional.

---

### Q54: How does the chunking strategy work for large files in AI analysis?

**Answer:** For large files in AI analysis, we use a chunking strategy. If the source code exceeds 14,000 characters (fullSourceMaxChars), we split it into chunks. We prefer to chunk at method boundaries to keep related code together. Each chunk is analyzed separately. For each chunk, we retrieve related context from the ProjectIndex using breadth-first search on the call graph. We limit the total context to 24,000 characters (contextMaxChars). The AI is called separately for each chunk, and results are merged. This ensures we stay within AI token limits while preserving as much context as possible.

---

### Q55: What is the Jaccard similarity coefficient and why did you choose it?

**Answer:** Jaccard similarity coefficient measures the similarity between two sets. For text, we tokenize descriptions into word sets and calculate J(A,B) = |A ∩ B| / |A ∪ B|. The result is between 0 (no similarity) and 1 (identical). I chose it for finding deduplication because it's simple, effective for text comparison, and handles minor variations in wording. If two findings have Jaccard similarity above a threshold (e.g., 0.7) and overlapping line ranges, we consider them duplicates. This works better than exact string matching which would fail if descriptions are worded differently.

---

### Q56: How does the retry mechanism work with exponential backoff?

**Answer:** The retry mechanism is implemented in the Completion class. When an AI call fails, we check if the error is retryable (rate limit/HTTP 429, timeout, unavailable/HTTP 5xx). If retryable, we wait with exponential backoff: first retry after 2 seconds, second retry after 4 seconds (doubling each time up to maxRetries). If the error is not retryable (invalid API key/HTTP 401/403, client errors/HTTP 4xx), we fail immediately. This prevents hammering the API during transient failures while quickly failing for permanent errors.

---

### Q57: What is the purpose of the evaluation framework and how does it work?

**Answer:** The evaluation framework is designed for academic comparison of analysis modes. It works by: (1) Loading a ground-truth dataset with known issues, (2) Running experiments where the same code is analyzed using STATIC_ONLY, AI_ONLY, and HYBRID modes, (3) Comparing the detected issues against the ground truth to count true positives (TP), false positives (FP), and false negatives (FN), (4) Calculating precision (TP/(TP+FP)), recall (TP/(TP+FN)), and F1 score (2*precision*recall/(precision+recall)), (5) Supporting manual rubric scoring where a human can rate explanation quality and correction correctness. This provides quantitative evidence of the hybrid approach's effectiveness.

---

### Q58: How do you handle the case where the same line has multiple issues?

**Answer:** Multiple issues on the same line are handled naturally by the data model. Each Finding is an independent object with its own ID, line number, category, severity, and details. Multiple findings can reference the same line number. In the frontend, Monaco Editor uses setModelMarkers which can display multiple markers on the same line. The severity mapping determines the marker type (error, warning, info, hint). Users can click on each issue independently to see its details. There's no special merging needed for same-line issues.

---

### Q59: What is the difference between validation at the API level vs. business logic level?

**Answer:** Validation at the API level (in controllers) focuses on HTTP-specific concerns: request format, content-type, required fields, basic type checking. Validation at the business logic level (in services) focuses on domain-specific concerns: code size limits, line length limits, AST node limits, semantic validity, business rule violations. In Verfes, SourceValidator handles business logic validation (code limits, brace depth, etc.) while Spring's @Valid handles API-level validation. This separation keeps concerns clean and makes validation logic reusable.

---

### Q60: How does the Monaco Editor integration work?

**Answer:** Monaco Editor integration involves: (1) Loading Monaco from a local copy (copied from node_modules to public/monaco/vs via npm script), (2) Defining a custom dark theme with specific token colors for keywords, strings, numbers, comments, types, and identifiers, (3) Using setModelMarkers to add issue markers based on severity (CRITICAL/HIGH→error, MEDIUM→warning, LOW→info, INFO→hint), (4) Using deltaDecorations to highlight the selected issue's line range with a custom CSS class, (5) Configuring editor options like font size, word wrap, minimap disabled, folding enabled, bracket pair colorization. The CodeEditor component wraps Monaco with React state and handles updates when issues change.

---

### Q61: What is the purpose of the StageListener and how does it work?

**Answer:** The StageListener is an interface for tracking progress during long-running analysis tasks. It has methods to report stage start, stage completion, and overall progress. ReviewJobService implements a StageListener that updates the Review entity with the current stage name, stage duration, and overall progress. The frontend polls the status endpoint and displays the current stage and progress bars. This provides real-time feedback to users about which stage the analysis is in (PARSING, STATIC_ANALYSIS, CONTEXT_EXTRACTION, AI_ANALYSIS, VALIDATION, REPORT_GENERATION).

---

### Q62: How do you handle the case where static analysis fails for one analyzer but succeeds for others?

**Answer:** StaticAnalysisOrchestrator handles analyzer failures gracefully. We submit all enabled analyzers to a thread pool with a timeout. If one analyzer throws an exception, it doesn't affect the others. We collect results from successful analyzers and note which ones failed. If all analyzers fail, staticOk is false. If some succeed and some fail, staticPartial is true. In the final status decision, we handle these cases: in STATIC_ONLY mode, if staticPartial, status is PARTIALLY_COMPLETED; in HYBRID mode, if staticPartial or staticOk is false, status is PARTIALLY_COMPLETED (assuming AI succeeds). This ensures partial results are still useful.

---

### Q63: What is the purpose of the ContextExtractor and what information does it extract?

**Answer:** The ContextExtractor extracts relevant code context to send to the AI. It extracts: (1) code structure (package name, imports, types with methods), (2) issue context snippets (code around the issue), (3) method signatures and declarations, (4) related type information. It uses AST-aware selection to identify the most relevant parts. It respects size limits (fullSourceMaxChars for source, contextMaxChars for context) and truncates less important parts if needed. The context helps the AI understand the code better and provide more accurate analysis.

---

### Q64: How does the translation engine ensure consistency across multiple files?

**Answer:** The translation engine ensures consistency through identifier mapping. We maintain an identifierMap that maps source language identifiers to target language identifiers. When translating multiple files sequentially, we pass the accumulated identifierMap from completed files to the AI for each new file. The AI uses this map to ensure consistent naming - if "UserService" was translated to "user_service" in the first file, it should use the same name in subsequent files. We also pass related module declarations and a list of all project modules to give the AI global context. The identifierMap is validated as part of the response validation.

---

### Q65: What is the difference between synchronous and asynchronous processing in your project?

**Answer:** Synchronous processing would block the HTTP thread while performing analysis, making the API unresponsive during long-running tasks. Asynchronous processing submits the task to a thread pool and immediately returns a response with a job ID. The frontend then polls for status. This allows the API to remain responsive and handle multiple concurrent requests. In Verfes, all long-running tasks (review analysis, project analysis, translation) are processed asynchronously using ThreadPoolTaskExecutor.

---

### Q66: How do you handle file encoding and character sets?

**Answer:** We rely on standard UTF-8 encoding throughout the application. Java handles UTF-8 by default. When reading files, we use standard Java I/O which defaults to UTF-8. When sending to the AI, we send the source as a UTF-8 string in JSON. The Monaco Editor displays UTF-8 correctly. We don't explicitly handle other character sets or encoding conversions. This is a limitation - files with non-UTF-8 encoding may not work correctly.

---

### Q67: What is the purpose of the different severity levels and how are they assigned?

**Answer:** Severity levels (CRITICAL, HIGH, MEDIUM, LOW, INFO) help users prioritize which issues to fix first. CRITICAL issues should be fixed immediately (e.g., security vulnerabilities), HIGH issues should be fixed soon (e.g., logical bugs), MEDIUM issues should be fixed eventually (e.g., performance issues), LOW issues are nice to fix (e.g., code style), INFO issues are informational. For static analysis, severity is mapped from tool-specific priorities (PMD: priority 1→CRITICAL, 2→HIGH, etc.; Checkstyle: ERROR→MEDIUM, WARNING→LOW). For AI analysis, the AI assigns severity based on its understanding of impact and likelihood.

---

### Q68: How does the system handle comments and documentation in analysis?

**Answer:** Comments and documentation are generally preserved in the source code sent to analysis tools. PMD and Checkstyle have rules specifically for Javadoc comments (missing Javadoc, incorrect Javadoc format). The AI can see comments and may use them to understand code intent. However, comments are not used in the AST-based rules in AstAnalyzer. In translation, comments are typically preserved in the translated code, though the AI may rewrite them to match the target language's conventions.

---

### Q69: What is the difference between a finding's category and its severity?

**Answer:** Category indicates the type of issue: SYNTAX (syntax errors), LOGICAL_BUG (logic errors), RUNTIME_ERROR (errors that occur at runtime), SECURITY (security vulnerabilities), PERFORMANCE (performance issues), CODE_SMELL (code quality problems), STYLE (style violations), MAINTAINABILITY (maintainability issues), RESOURCE_MANAGEMENT (resource handling), BEST_PRACTICE (best practice violations). Severity indicates how urgent it is to fix: CRITICAL, HIGH, MEDIUM, LOW, INFO. A single category can have different severities (e.g., a LOGICAL_BUG could be HIGH or MEDIUM depending on impact).

---

### Q70: How do you ensure the AI doesn't return code that could be executed maliciously?

**Answer:** We ensure this through: (1) explicit instructions in the system prompt to return only analysis findings, not executable code, (2) validating that the response is a JSON array of findings, not executable code, (3) never providing an execution environment to the AI, (4) validating that any suggested corrections are code snippets, not full programs, and (5) user must explicitly apply corrections (they're not auto-executed). The AI's output is always validated as structured data, not executed.

---

### Q71: What is the purpose of the different finding sources (JAVAPARSER, PMD, CHECKSTYLE, LLM, HYBRID, CROSS_FILE)?

**Answer:** Finding sources indicate which tool or method detected the issue. This helps users understand the provenance of findings and trust them accordingly. JAVAPARSER, PMD, and CHECKSTYLE are deterministic rule-based tools. LLM indicates the AI found it. HYBRID indicates both static tools and AI found it (providing stronger evidence). CROSS_FILE indicates it was detected by cross-file analysis requiring multiple files. Users can filter by source and may trust HYBRID findings more than LLM-only findings.

---

### Q72: How does the system handle incremental analysis when code is edited?

**Answer:** For single-file analysis, we use SHA-256 hash deduplication. If the user edits the code and re-analyzes, the hash will be different, so a new analysis is triggered. For project analysis, we have an LRU cache keyed by a digest of the source and context. If a file is edited and re-analyzed with the same context, it may hit the cache. However, there's no automatic incremental analysis - users must explicitly re-analyze. The workspace maintains edited text, but analysis must be manually triggered.

---

### Q73: What is the difference between the review pipeline and the project review pipeline?

**Answer:** The review pipeline (ReviewPipeline) handles single-file analysis. It has stages for parsing, static analysis, context extraction, AI analysis, validation, and reporting. The project review pipeline (ProjectReviewService) handles multi-file analysis. It builds a ProjectIndex for symbol resolution, runs CrossFileRules for cross-file issues, and then uses ProjectFileReviewer to analyze individual files. ProjectFileReviewer can use the review pipeline for individual file analysis or implement its own chunking for large files. The project pipeline adds cross-file understanding and caching.

---

### Q74: How do you handle the case where the AI returns a response that doesn't match the expected JSON schema?

**Answer:** If the AI returns a response that doesn't match the expected JSON schema, the AiResponseValidator will reject it. We first try to extract JSON from the response (handling code fences). If JSON parsing fails, we throw an AiResponseException. If JSON parses but doesn't have the required structure (not an array, missing required fields, wrong field types), we reject the entire response or individual items. We never try to fix or guess at the structure - if validation fails, the analysis fails with a clear error message. This prevents corrupted or invalid data from entering the system.

---

### Q75: What is the purpose of the nonce in the AI prompt and how does it prevent injection?

**Answer:** The nonce is a random unique value included in the system prompt. We instruct the AI to include this nonce in its response. When we receive the response, we verify that the nonce matches. If it doesn't match, it indicates the response may have been influenced by injected instructions from the source code (prompt injection attack). This is a defense-in-depth measure. Even if an attacker crafts source code that tries to manipulate the AI, they would need to know the nonce to successfully bypass this check. Since the nonce is generated per-request and not included in the source code, the attacker cannot predict it.

---

### Q76: How does the system handle different programming languages in translation?

**Answer:** The translation engine supports 10 languages: Java, Python, JavaScript, TypeScript, C, C++, C#, Go, Kotlin, and Rust. This is implemented in the TranslationLanguage enum which maps each language to its editor language name, file extensions, and output path conventions. Language inference is done by file extension. Users can correct the inferred language if needed. The AI prompt is generic - it instructs the AI to translate between the specified source and target languages without being language-specific. The AI's training includes all these languages, so it can handle any pair. We don't need language-specific logic - the AI handles the translation.

---

### Q77: What is the difference between local file storage and in-memory storage in your project?

**Answer:** In-memory storage is used for most data: reviews, issues, workspaces, translation jobs. This is fast but data is lost when the application restarts. Local file storage is used only for single-file review history. Reviews are saved as JSON files in `~/.verfes/reports`. This persists across restarts. The trade-off is simplicity vs. persistence. We chose in-memory for most data because it's simpler, faster, and sufficient for a single-user tool. File-based persistence for reviews ensures users don't lose important analysis results on restart.

---

### Q78: How does the rate limiting work and why is it needed?

**Answer:** Rate limiting is implemented in RateLimitFilter as a simple filter that tracks requests per minute per IP address (or globally). It's configured to allow 10 reviews per minute. Rate limiting is needed to prevent abuse, protect the AI API from excessive calls (which could hit rate limits or consume quota), and ensure fair resource usage. Without rate limiting, a malicious user could submit thousands of requests, exhausting system resources and API quota.

---

### Q79: What is the purpose of the different analysis stages and why are they separated?

**Answer:** The analysis stages (VALIDATING_SOURCE, PARSING_JAVA_CODE, RUNNING_STATIC_ANALYSIS, EXTRACTING_CODE_CONTEXT, RUNNING_AI_ANALYSIS, VALIDATING_FINDINGS, GENERATING_REVIEW_REPORT) are separated to provide clear progress feedback to users and to isolate failures. Each stage has a specific responsibility and can fail independently. Separating them allows us to report which stage failed and why. It also allows for retry logic at the stage level. For example, if AI analysis fails, we don't need to re-run static analysis. This granular staging makes the system more robust and debuggable.

---

### Q80: How do you handle the case where the user provides the same source code multiple times?

**Answer:** We handle this using SHA-256 hash deduplication. When a review is submitted, we calculate the SHA-256 hash of the source code. We check if there's an existing active review with the same hash. If there is, we return the existing review ID instead of creating a new one. This prevents redundant work and improves performance. However, this only applies to active reviews. Once a review is completed or expired, it won't be reused. Users can also explicitly request a new analysis if needed.

---

## Additional Questions

### Q81: What testing did you perform?

**Answer:** Testing included: (1) Unit tests for static analyzers, validation, and core logic (79 JUnit tests), (2) Frontend component tests (28 Vitest tests), (3) End-to-end browser tests (10 Playwright tests), (4) Manual testing of all features including single-file analysis, multi-file analysis, ZIP upload, GitHub import, and translation. The verification report documents successful tests with the gemini-flash-lite-latest model for AI features and static analysis for all modes.

---

### Q82: What tools did you use for development?

**Answer:** Development tools included: IntelliJ IDEA or VS Code for coding, Maven for build management, npm for frontend dependency management, Git for version control, Postman or browser DevTools for API testing, Chrome for browser testing, and Playwright for end-to-end testing. The backend was built with Java 21 and Maven, the frontend with Node.js, npm, and Vite.

---

### Q83: What challenges did you face during development?

**Answer:** Challenges included: (1) Integrating multiple static analysis tools with different interfaces and normalizing their findings, (2) Designing the hybrid analysis workflow to effectively merge static and AI findings, (3) Implementing cross-file symbol resolution with JavaParser, (4) Handling AI response validation to prevent hallucinations, (5) Managing state in the frontend with workspace and analysis progress, (6) Configuring Spring AI to work with Gemini's OpenAI-compatible endpoint, (7) Balancing token limits for AI context while providing meaningful analysis.

---

### Q84: What would you do differently if you were to start over?

**Answer:** If starting over, I might: (1) Add a database for better persistence and querying, (2) Implement user authentication for multi-user support, (3) Add more comprehensive secret redaction with semantic analysis, (4) Implement circuit breakers for better resilience, (5) Add IDE integrations (VS Code extension) for better workflow, (6) Add support for more programming languages in static analysis, (7) Implement semantic equivalence verification for translated code (possibly through compilation). However, these would increase complexity and the current scope was appropriate for a final-year project.

---

### Q85: How does your project compare to commercial tools like SonarQube?

**Answer:** Compared to SonarQube, Verfes is: simpler and more lightweight (no database, easier setup), more focused on education and understanding (clear explanations, provenance tracking), more experimental with AI integration (hybrid approach, response validation), includes cross-language translation (SonarQube doesn't), and free and open-source. SonarQube is more mature, has better rule coverage, supports more languages, has enterprise features, and has a larger community. Verfes demonstrates hybrid AI+static analysis while SonarQube is primarily rule-based with AI as an add-on.

---

### Q86: What is the role of the configuration files (application.yml, pom.xml, package.json)?

**Answer:** application.yml contains all backend configuration: server settings, Spring configuration, application-specific limits, static analyzer configuration, AI provider settings, evaluation settings. pom.xml defines the Java project structure, dependencies (Spring Boot, Spring AI, PMD, Checkstyle, JavaParser, etc.), and build plugins. package.json defines the frontend project structure, dependencies (React, TypeScript, Monaco Editor, Radix UI, etc.), and build scripts (dev, build, test). These files are the single source of truth for configuration and dependencies.

---

### Q87: How do you handle version compatibility and updates?

**Answer:** Version compatibility is managed through dependency versions in pom.xml and package.json. We use specific versions (Spring Boot 3.4.5, Spring AI 1.0.0, React 18, etc.) to ensure reproducibility. The Spring Boot parent manages transitive dependency versions. For updates, we would test the new versions, update the version numbers, and run the test suite. The verification report documents the specific versions used during testing.

---

### Q88: What is the deployment process?

**Answer:** Deployment is simple: (1) Build the backend with `mvn clean package`, (2) Build the frontend with `npm run build`, (3) Run the backend JAR with `java -jar backend/target/ai-code-review-1.0.0.jar`, (4) Serve the frontend static files with a web server or use the Vite dev server. For production, you'd configure environment variables (GEMINI_API_KEY, BACKEND_PORT, etc.), set up a reverse proxy (nginx), and potentially use a process manager (systemd). The application is designed to be self-contained and doesn't require external services except the optional AI API.

---

### Q89: How do you monitor the application in production?

**Answer:** Currently, the application has basic monitoring: health check endpoint at /api/v1/health, capabilities endpoint at /api/v1/system/capabilities, and logging of errors. There's no comprehensive monitoring, metrics collection, or alerting. This is a limitation. For production, you'd want to add metrics (Prometheus), logging (ELK stack), tracing (OpenTelemetry), and alerting (PagerDuty). However, for the current scope and single-user use case, basic logging is sufficient.

---

### Q90: What is the learning outcome from this project?

**Answer:** Learning outcomes include: (1) Deep understanding of static analysis techniques and tools (PMD, Checkstyle, JavaParser), (2) Experience with AI integration using Spring AI and LLM APIs, (3) Understanding of hybrid approaches combining rule-based and AI systems, (4) Full-stack development with Spring Boot and React, (5) REST API design and implementation, (6) Asynchronous processing with thread pools, (7) Cross-file dependency analysis and graph algorithms, (8) Prompt engineering and response validation, (9) Code translation challenges, (10) Software architecture and design patterns. This project provided practical experience with modern software engineering practices and AI integration.

---

## Summary

This document provides 90+ project-specific viva questions covering beginner, intermediate, and advanced topics. All answers are consistent with the actual codebase and documented architecture. Key points to remember:

- **Hybrid architecture** is the key innovation
- **Static analysis works offline** without API key
- **AI requires Gemini API key** (currently not configured)
- **No ML training** - uses pretrained LLM
- **Cross-file analysis** with symbol resolution
- **Response validation** prevents hallucinations
- **Java-only** for static analysis
- **10 languages** for translation
- **No database** - in-memory storage
- **Honest about limitations**

Be confident in your answers, reference the documentation when needed, and focus on what you actually built and understand.
