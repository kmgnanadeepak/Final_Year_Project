# Backend Explanation

**Project:** Verfes - AI-Powered Code Review Platform  
**Date:** December 8, 2026

**Note:** This document provides a comprehensive overview of the Spring Boot backend. For detailed package-by-package analysis, refer to the subagent exploration output which documented all classes, methods, and interactions.

---

## Part 1: Package Structure Overview

### Root Package: com.codereview

**Main Class:** `CodeReviewApplication.java`
- Spring Boot application entry point
- Enables `@ConfigurationPropertiesScan`

### Package Summary

| Package | Purpose | Key Classes |
|---------|---------|------------|
| `ai` | AI analysis layer | AiAnalysisService, PromptBuilder, SpringAiProvider |
| `ai.prompt` | Prompt engineering | PromptBuilder, SecretRedactor |
| `ai.provider` | AI provider abstraction | AiProvider, SpringAiProvider, AiResult |
| `ai.response` | AI response processing | AiResponseValidator, ValidatedAiResponse |
| `common` | Shared domain models | Category, Severity, Finding, ReviewMode |
| `config` | Configuration | AppProperties, AsyncConfig, WebConfig |
| `context` | Context extraction | ContextExtractor, ContextBundle |
| `dashboard` | Dashboard API | DashboardController |
| `evaluation` | Evaluation framework | EvaluationService, EvaluationController |
| `exception` | Exception handling | GlobalExceptionHandler, ErrorResponse |
| `parser` | Java parsing | JavaParserService, ParseOutcome |
| `project` | Project-level analysis | ProjectReviewService, ProjectIndex, CrossFileRules |
| `report` | Report generation | PdfReportService |
| `review` | Single-file review core | ReviewService, ReviewPipeline, ReviewController |
| `staticanalysis` | Static analysis integration | StaticAnalysisOrchestrator, AstAnalyzer |
| `staticanalysis.pmd` | PMD integration | PmdAnalyzer |
| `staticanalysis.checkstyle` | Checkstyle integration | CheckstyleAnalyzer |
| `translation` | Code translation | TranslationEngine, TranslationController |
| `validation` | Input validation | SourceValidator |
| `workspace` | Workspace management | WorkspaceService, WorkspaceController |

---

## Part 2: How the Application Starts

### Startup Sequence

1. **CodeReviewApplication.main()**
   - Spring Boot application launches
   - `@ConfigurationPropertiesScan` scans for configuration classes

2. **Configuration Loading**
   - `application.yml` loaded
   - Environment variables read (GEMINI_API_KEY, AI_MODEL, etc.)
   - `.env` files imported if present
   - `AppProperties` record instantiated with configuration

3. **Bean Initialization**
   - All `@Component`, `@Service`, `@Controller` classes instantiated
   - Dependency injection performed
   - `AsyncConfig` creates thread pools
   - `StaticAnalysisOrchestrator` initializes analyzers

4. **Server Startup**
   - Tomcat embedded server starts
   - Listens on configured port (default 8080)
   - Context path: `/`

5. **Application Ready**
   - Health endpoint available at `/api/v1/health`
   - Capabilities endpoint available at `/api/v1/system/capabilities`

---

## Part 3: Dependency Injection

### Spring Boot DI Usage

**Annotation-based injection:**
- `@Component` - General components
- `@Service` - Service layer
- `@Controller` - REST controllers
- `@ConfigurationProperties` - Configuration classes

**Constructor injection:**
- Preferred throughout the codebase
- Example:
  ```java
  public AiAnalysisService(AiProvider provider, PromptBuilder prompts, ...) {
    this.provider = provider;
    this.prompts = prompts;
  }
  ```

**Key dependencies:**
- Controllers depend on Services
- Services depend on other Services and Analyzers
- Analyzers depend on nothing (independent)

---

## Part 4: REST API Endpoints

### Complete API Reference

| Method | Endpoint | Purpose | Controller | Service |
|--------|----------|---------|------------|---------|
| GET | /api/v1/health | Health check | SystemController | None |
| GET | /api/v1/system/capabilities | System info | SystemController | Multiple |
| POST | /api/v1/reviews | Submit review | ReviewController | ReviewService |
| GET | /api/v1/reviews | List reviews | ReviewController | ReviewHistory |
| GET | /api/v1/reviews/{id} | Get review detail | ReviewController | ReviewService |
| GET | /api/v1/reviews/{id}/status | Get review status | ReviewController | ReviewService |
| GET | /api/v1/reviews/{id}/issues | Get review issues | ReviewController | ReviewService |
| DELETE | /api/v1/reviews/{id} | Delete review | ReviewController | ReviewService |
| DELETE | /api/v1/reviews | Clear all reviews | ReviewController | ReviewService |
| GET | /api/v1/reviews/{id}/export/json | Export JSON | ReviewController | ReviewService |
| GET | /api/v1/reviews/{id}/export/pdf | Export PDF | ReviewController | PdfReportService |
| POST | /api/v1/project-reviews | Submit project review | ProjectReviewController | ProjectReviewService |
| GET | /api/v1/project-reviews/{id} | Get project review | ProjectReviewController | ProjectReviewService |
| DELETE | /api/v1/project-reviews/{id} | Cancel project review | ProjectReviewController | ProjectReviewService |
| POST | /api/v1/workspaces | Create workspace | WorkspaceController | WorkspaceService |
| PUT | /api/v1/workspaces/{id} | Replace workspace | WorkspaceController | WorkspaceService |
| GET | /api/v1/workspaces/{id} | Get workspace | WorkspaceController | WorkspaceService |
| DELETE | /api/v1/workspaces/{id} | Delete workspace | WorkspaceController | WorkspaceService |
| POST | /api/v1/workspaces/zip | Create from ZIP | WorkspaceController | WorkspaceService |
| POST | /api/v1/workspaces/github/info | GitHub repo info | WorkspaceController | GithubImportService |
| POST | /api/v1/workspaces/github | Import from GitHub | WorkspaceController | WorkspaceService, GithubImportService |
| POST | /api/v1/workspaces/export | Export workspace | WorkspaceController | WorkspaceService |
| GET | /api/v1/translations/languages | List languages | TranslationController | TranslationLanguage enum |
| POST | /api/v1/translations | Start translation | TranslationController | TranslationJobs |
| GET | /api/v1/translations/{id} | Get translation job | TranslationController | TranslationJobs |
| DELETE | /api/v1/translations/{id} | Cancel translation | TranslationController | TranslationJobs |
| GET | /api/v1/dashboard/summary | Dashboard summary | DashboardController | ReviewRepository |
| GET | /api/v1/dashboard/statistics | Dashboard statistics | DashboardController | ReviewRepository |
| GET | /api/v1/evaluation/experiments | List experiments | EvaluationController | EvaluationRepository |
| POST | /api/v1/evaluation/experiments | Run experiment | EvaluationController | EvaluationService |
| GET | /api/v1/evaluation/status | Evaluation status | EvaluationController | EvaluationService |

---

## Part 5: Request Flow

### Typical Request Flow

```
HTTP Request
    ↓
Tomcat
    ↓
DispatcherServlet
    ↓
Controller (e.g., ReviewController)
    ↓
Service (e.g., ReviewService)
    ↓
Analyzer / AI Provider
    ↓
Repository (In-Memory)
    ↓
Response
    ↓
JSON Response
```

### Example: Submit Review Request

**Request:**
```http
POST /api/v1/reviews
Content-Type: application/json

{
  "fileName": "Example.java",
  "language": "java",
  "sourceCode": "public class Example { ... }",
  "mode": "HYBRID",
  "externalAiConsent": true
}
```

**Flow:**
1. Tomcat receives HTTP request
2. DispatcherServlet routes to ReviewController.submit()
3. ReviewController calls ReviewService.submit()
4. ReviewService validates source, checks AI availability
5. ReviewService creates Review entity, saves to ReviewRepository
6. ReviewService submits to ThreadPoolTaskExecutor
7. Returns ReviewSubmitted with ID
8. Frontend receives response, starts polling

---

## Part 6: Service Communication

### Service Dependencies

**ReviewService depends on:**
- ReviewRepository (in-memory storage)
- ReviewHistory (file-based persistence)
- SourceValidator (input validation)
- ReviewJobService (async execution)
- ReviewStateService (state management)
- AiAnalysisService (AI availability check)
- ThreadPoolTaskExecutor (async execution)

**ReviewPipeline depends on:**
- JavaParserService (parsing)
- StaticAnalysisOrchestrator (static analysis)
- ContextExtractor (context extraction)
- SecretRedactor (secret redaction)
- AiAnalysisService (AI analysis)
- FindingMerger (result merging)

**ProjectReviewService depends on:**
- WorkspaceService (workspace management)
- JavaParserService (parsing)
- SourceValidator (validation)
- ProjectFileReviewer (file analysis)
- AiAnalysisService (AI analysis)
- ThreadPoolTaskExecutor (async execution)

**TranslationEngine depends on:**
- AiProvider (AI calls)
- SecretRedactor (redaction)
- ObjectMapper (JSON processing)
- AppProperties (configuration)

---

## Part 7: Error Handling

### Global Exception Handler

**Class:** `GlobalExceptionHandler`  
**Location:** `com.codereview.exception`

**Handles:**
- ApiException (custom API errors)
- AiProviderException (AI provider errors)
- General exceptions

**Returns:** Consistent ErrorResponse with status, code, message, details

### Error Types

**AiProviderException.Kind:**
- NOT_CONFIGURED - No API key
- INVALID_API_KEY - Key rejected
- RATE_LIMITED - HTTP 429
- TIMEOUT - Request timed out
- UNAVAILABLE - HTTP 5xx
- INVALID_RESPONSE - Malformed response
- OTHER - Other errors

---

## Part 8: Results Return

### Response Format

**ReviewSubmitted:**
```json
{
  "id": "uuid",
  "status": "PENDING",
  "createdAt": "2026-12-08T10:00:00Z",
  "deduplicated": false
}
```

**ReviewDetail:**
```json
{
  "id": "uuid",
  "fileName": "Example.java",
  "language": "java",
  "sourceCode": "...",
  "mode": "HYBRID",
  "status": "COMPLETED",
  "issues": [...],
  "analyzers": [...],
  "ai": {...}
}
```

**IssueDto:**
```json
{
  "id": "uuid",
  "title": "String comparison with ==",
  "line": 15,
  "category": "LOGICAL_BUG",
  "severity": "HIGH",
  "source": "LLM",
  "explanation": "...",
  "recommendation": "...",
  "codeSnippet": "...",
  "suggestedCorrection": "..."
}
```

---

## Part 9: Workspace Management

### Storage

**Type:** In-memory LRU cache  
**Class:** `WorkspaceService`

**Configuration:**
- Max workspaces: 8 (configurable)
- Max files per workspace: 500
- Max total bytes: 8 MB
- Idle timeout: 60 minutes

**Operations:**
- create() - Create new workspace
- store() - Add file to workspace
- replace() - Replace file content
- get() - Retrieve workspace
- delete() - Delete workspace
- validate() - Validate workspace state

**No persistence:** Workspaces lost on restart

---

## Part 10: Data Storage

### Storage Types

**1. In-Memory Repositories**
- ReviewRepository - Active reviews
- ReviewIssueRepository - Review issues
- AiExecutionRepository - AI execution metadata
- AnalyzerExecutionRepository - Static analyzer metadata
- EvaluationRepository - Evaluation experiments

**2. File System**
- ReviewHistory - Single-file reviews as JSON files
- Location: `~/.verfes/reports` (configurable)
- Format: JSON-lines per review

**3. No Database**
- No SQL database
- No NoSQL database
- SQLite only for migration utility

---

## Part 11: Asynchronous Processing

### Thread Pools

**Configured in AsyncConfig:**
- aiExecutor - AI analysis tasks
- reviewExecutor - Review job tasks
- projectExecutor - Project review tasks
- translationExecutor - Translation tasks

### Async Workflow

1. Service.submit() creates task
2. Task submitted to ThreadPoolTaskExecutor
3. Task runs on worker thread
4. Status updated via StageListener
5. Frontend polls for status
6. On completion: result saved to repository

---

## Part 12: Static Analysis Integration

### StaticAnalysisOrchestrator

**Purpose:** Run multiple analyzers in parallel

**Process:**
1. Create temp directory with source file
2. Submit all enabled analyzers to thread pool
3. Collect results with timeout
4. Deduplicate findings
5. Clean up temp directory

**Enabled Analyzers:**
- PmdAnalyzer (PMD)
- CheckstyleAnalyzer (Checkstyle)
- AstAnalyzer (JavaParser-based)

**Configuration:**
- enabled-analyzers: "pmd,checkstyle,ast"
- timeout-seconds: 30
- max-pool-size: 4

---

## Part 13: AI Integration

### AiAnalysisService

**Purpose:** Manage AI provider calls

**Methods:**
- available() - Check if AI is configured
- providerName() - Get provider name
- modelName() - Get model name
- call() - Execute AI call with retry
- validate() - Validate AI response

### SpringAiProvider

**Purpose:** Implement AiProvider using Spring AI with Gemini

**Configuration:**
- Base URL: https://generativelanguage.googleapis.com
- Path: /v1beta/openai/chat/completions
- Model: gemini-flash-lite-latest (configurable)
- Temperature: 0.1
- Max tokens: 8192
- Timeout: 60 seconds

**Key Method:**
```java
complete(String systemPrompt, String userPrompt)
```

### PromptBuilder

**Purpose:** Build structured prompts for LLM

**Features:**
- System prompt with role and instructions
- User prompt with source code and context
- Nonce for injection protection
- Versioned prompts (prompt-version: v1)

### SecretRedactor

**Purpose:** Redact credentials before sending to AI

**Pattern:** `(?i).*(password|passwd|pwd|secret|api_?key|access_?key|token).*`

### AiResponseValidator

**Purpose:** Validate AI JSON response

**Validations:**
- JSON structure
- Required fields
- Line number ranges
- Code snippet matching
- Category/severity validity

---

## Part 14: Project Analysis

### ProjectIndex

**Purpose:** Build symbol table for cross-file analysis

**Components:**
- JavaParser symbol resolution
- MemoryTypeSolver for project types
- ReflectionTypeSolver for JVM types
- Call graph (TYPE, CALL edges)

**Methods:**
- build() - Parse all files and build index
- resolve() - Resolve symbols
- context() - Get context for analysis

### CrossFileRules

**Purpose:** Detect cross-file issues

**Rules:**
- Dependency cycles (Tarjan SCC)
- Duplicate method bodies
- CALL_ARITY mismatches
- INJECTION_TARGET violations
- LAYER_BYPASS violations
- ENTITY_RESPONSE violations
- NULL_CONTRACT violations
- SILENT_CALL_FAILURE
- WRITE_BOUNDARY violations

---

## Part 15: Translation

### TranslationEngine

**Purpose:** Translate code between languages using AI

**Methods:**
- available() - Check AI availability
- plan() - Validate and plan translation
- translate() - Execute translation

**Process:**
1. Redact source
2. Build input JSON with identifier map
3. Add related module declarations
4. Call AI with translation prompt
5. Parse and validate response
6. Return result with metadata

### TranslationJobs

**Purpose:** Manage async translation jobs

**Features:**
- In-memory job storage
- Async execution
- Progress tracking
- Identifier map propagation
- Failure handling

---

## Summary

The Spring Boot backend is:

- **Layered:** Controllers → Services → Analyzers → Repositories
- **Dependency-injected:** Spring Boot manages all dependencies
- **Asynchronous:** Long-running tasks on thread pools
- **In-memory:** Most data in memory, some on file system
- **No database:** Simplifies deployment
- **Well-organized:** Clear package structure and separation of concerns

**Key flows:**
1. Review submission → validation → async analysis → result
2. Project analysis → workspace → index → cross-file rules → results
3. Translation → plan → AI call → validation → result

**For detailed class-by-class analysis, refer to the subagent exploration output which documented all packages, classes, methods, and interactions.**
