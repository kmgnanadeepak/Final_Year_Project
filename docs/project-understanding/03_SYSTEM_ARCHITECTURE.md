# System Architecture

**Project:** Verfes - AI-Powered Code Review Platform  
**Date:** December 8, 2026

---

## Part 1: High-Level System Architecture

### Architecture Overview

Verfes follows a **client-server architecture** with clear separation of concerns:

```
┌─────────────────────────────────────────────────────────────────┐
│                         CLIENT SIDE                              │
│                    (Browser - React/TypeScript)                  │
├─────────────────────────────────────────────────────────────────┤
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐        │
│  │ Monaco Editor│  │   React UI   │  │ React Query  │        │
│  │  (Code View) │  │  (Pages)     │  │ (State Mgmt) │        │
│  └──────────────┘  └──────────────┘  └──────────────┘        │
│         │                 │                 │                 │
│         └─────────────────┴─────────────────┘                 │
│                           │                                   │
│                    HTTP/REST API                              │
└───────────────────────────┼───────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────────┐
│                        SERVER SIDE                               │
│                   (Spring Boot - Java 21)                         │
├─────────────────────────────────────────────────────────────────┤
│  ┌──────────────────────────────────────────────────────────┐   │
│  │                    CONTROLLER LAYER                       │   │
│  │  ReviewController  ProjectReviewController               │   │
│  │  TranslationController  WorkspaceController               │   │
│  │  DashboardController  EvaluationController                │   │
│  └──────────────────────────────────────────────────────────┘   │
│                           │                                       │
│                           ▼                                       │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │                     SERVICE LAYER                         │   │
│  │  ReviewService  ProjectReviewService  TranslationEngine   │   │
│  │  ReviewPipeline  AiAnalysisService  WorkspaceService      │   │
│  └──────────────────────────────────────────────────────────┘   │
│                           │                                       │
│                           ▼                                       │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │                 ANALYSIS ENGINES                         │   │
│  │  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌─────────┐ │   │
│  │  │   PMD    │  │Checkstyle│  │JavaParser│  │   AI    │ │   │
│  │  │ Analyzer │  │ Analyzer │  │ Analyzer │  │Provider │ │   │
│  │  └──────────┘  └──────────┘  └──────────┘  └─────────┘ │   │
│  └──────────────────────────────────────────────────────────┘   │
│                           │                                       │
│                           ▼                                       │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │                   DATA LAYER                               │   │
│  │  In-Memory Repositories  Local JSON Files  Workspace Cache│   │
│  └──────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────┘
                            │
                            ▼
                    ┌───────────────┐
                    │ External APIs │
                    │  (Gemini AI)  │
                    └───────────────┘
```

### Key Architectural Principles

1. **Separation of Concerns**
   - Controllers handle HTTP requests
   - Services contain business logic
   - Analyzers are independent and pluggable
   - Repositories manage data access

2. **Layered Architecture**
   - Presentation Layer (React UI)
   - API Layer (Spring Controllers)
   - Service Layer (Business Logic)
   - Analysis Layer (Static Analyzers + AI)
   - Data Layer (In-Memory + File System)

3. **Dependency Injection**
   - Spring Boot manages all dependencies
   - Services are injected into controllers
   - Analyzers are injected into orchestrator
   - Enables easy testing and swapping

4. **Asynchronous Processing**
   - Long-running tasks run on thread pools
   - Frontend polls for status updates
   - Non-blocking API responses

---

## Part 2: Frontend-Backend Communication

### Communication Flow

```
┌─────────────┐                    ┌─────────────┐
│   Browser   │                    │   Backend   │
│   (React)   │                    │ (Spring)    │
└──────┬──────┘                    └──────┬──────┘
       │                                  │
       │  1. HTTP POST /api/v1/reviews   │
       │     {sourceCode, mode, ...}     │
       │─────────────────────────────────>│
       │                                  │
       │  2. HTTP 200 {id, status}       │
       │<─────────────────────────────────│
       │                                  │
       │  3. HTTP GET /api/v1/reviews/{id}/status (polling)
       │─────────────────────────────────>│
       │                                  │
       │  4. HTTP 200 {status, stage}     │
       │<─────────────────────────────────│
       │          (repeat 3-4)             │
       │                                  │
       │  5. HTTP GET /api/v1/reviews/{id}
       │─────────────────────────────────>│
       │                                  │
       │  6. HTTP 200 {review, issues}     │
       │<─────────────────────────────────│
```

### API Proxy Configuration

**File:** `frontend/vite.config.ts`

```typescript
server: {
  proxy: {
    '/api': {
      target: 'http://127.0.0.1:8080',
      changeOrigin: true
    },
    '/swagger-ui': {
      target: 'http://127.0.0.1:8080',
      changeOrigin: true
    }
  }
}
```

**Purpose:** Frontend dev server proxies API requests to backend to avoid CORS issues.

### REST API Design

All APIs follow RESTful conventions:
- **POST** - Create resources (submit review, start translation)
- **GET** - Retrieve resources (get review, list history)
- **DELETE** - Remove resources (delete review, cancel job)
- **PATCH** - Partial updates (update evaluation rubric)

**Base URL:** `/api/v1`

**Response Format:** JSON with consistent error handling

---

## Part 3: AI Provider Integration

### AI Integration Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    Spring Boot Backend                       │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│  ┌──────────────────┐                                       │
│  │ AiAnalysisService│                                       │
│  │  - Orchestrates  │                                       │
│  │    AI calls      │                                       │
│  └────────┬─────────┘                                       │
│           │                                                 │
│           ▼                                                 │
│  ┌──────────────────┐                                       │
│  │  PromptBuilder   │                                       │
│  │  - Builds system │                                       │
│  │    and user      │                                       │
│  │    prompts       │                                       │
│  └────────┬─────────┘                                       │
│           │                                                 │
│           ▼                                                 │
│  ┌──────────────────┐                                       │
│  │ SecretRedactor   │                                       │
│  │  - Redacts       │                                       │
│  │    credentials   │                                       │
│  └────────┬─────────┘                                       │
│           │                                                 │
│           ▼                                                 │
│  ┌──────────────────┐                                       │
│  │ SpringAiProvider │                                       │
│  │  - Implements    │                                       │
│  │    AiProvider    │                                       │
│  └────────┬─────────┘                                       │
│           │                                                 │
│           ▼                                                 │
│  ┌──────────────────┐                                       │
│  │  Spring AI       │                                       │
│  │  OpenAI Client   │                                       │
│  └────────┬─────────┘                                       │
│           │                                                 │
│           ▼                                                 │
│  ┌──────────────────┐                                       │
│  │ Gemini API       │                                       │
│  │ OpenAI-Compatible│                                      │
│  │ Endpoint         │                                       │
│  └──────────────────┘                                       │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

### Key Components

**1. AiAnalysisService**
- Location: `backend/src/main/java/com/codereview/ai/AiAnalysisService.java`
- Responsibility: Manages AI provider calls with retries
- Methods: `available()`, `call()`, `validate()`

**2. PromptBuilder**
- Location: `backend/src/main/java/com/codereview/ai/prompt/PromptBuilder.java`
- Responsibility: Builds versioned prompts from templates
- Features: System prompt, user prompt, nonce-based fencing

**3. SecretRedactor**
- Location: `backend/src/main/java/com/codereview/ai/prompt/SecretRedactor.java`
- Responsibility: Redacts credential-like values before sending to AI
- Pattern: Detects password, secret, api_key, token patterns

**4. SpringAiProvider**
- Location: `backend/src/main/java/com/codereview/ai/provider/SpringAiProvider.java`
- Responsibility: Implements AiProvider using Spring AI with Gemini
- Configuration: Base URL, API path, model, temperature, max tokens

**5. AiResponseValidator**
- Location: `backend/src/main/java/com/codereview/ai/response/AiResponseValidator.java`
- Responsibility: Parses and validates LLM JSON output
- Validation: Line numbers, code snippets, required fields

---

## Part 4: Backend Component Diagram

### Package Structure

```
com.codereview
├── CodeReviewApplication.java
├── ai/
│   ├── AiAnalysisService.java
│   ├── prompt/
│   │   ├── PromptBuilder.java
│   │   └── SecretRedactor.java
│   ├── provider/
│   │   ├── AiProvider.java (interface)
│   │   ├── SpringAiProvider.java
│   │   ├── AiResult.java
│   │   └── Completion.java
│   └── response/
│       ├── AiResponseValidator.java
│       ├── AiReviewResponse.java
│       └── ValidatedAiResponse.java
├── common/
│   ├── Category.java (enum)
│   ├── Severity.java (enum)
│   ├── ReviewMode.java (enum)
│   ├── Finding.java
│   └── ...
├── config/
│   ├── AppProperties.java
│   ├── AsyncConfig.java
│   └── WebConfig.java
├── context/
│   ├── ContextExtractor.java
│   └── ContextBundle.java
├── dashboard/
│   └── DashboardController.java
├── evaluation/
│   ├── EvaluationService.java
│   └── EvaluationController.java
├── exception/
│   ├── GlobalExceptionHandler.java
│   └── ErrorResponse.java
├── parser/
│   ├── JavaParserService.java
│   └── ParseOutcome.java
├── project/
│   ├── ProjectReviewService.java
│   ├── ProjectIndex.java
│   ├── ProjectFileReviewer.java
│   └── CrossFileRules.java
├── report/
│   └── PdfReportService.java
├── review/
│   ├── ReviewService.java
│   ├── ReviewController.java
│   ├── ReviewPipeline.java
│   ├── ReviewJobService.java
│   ├── FindingMerger.java
│   └── ReviewHistory.java
├── staticanalysis/
│   ├── StaticAnalysisOrchestrator.java
│   ├── AstAnalyzer.java
│   ├── pmd/
│   │   └── PmdAnalyzer.java
│   └── checkstyle/
│       └── CheckstyleAnalyzer.java
├── translation/
│   ├── TranslationEngine.java
│   ├── TranslationController.java
│   └── TranslationJobs.java
├── validation/
│   ├── SourceValidator.java
│   └── ValidatedSource.java
└── workspace/
    ├── WorkspaceService.java
    ├── WorkspaceController.java
    └── GithubImportService.java
```

### Component Relationships

```
┌─────────────────────────────────────────────────────────────┐
│                      CONTROLLERS                              │
│  ReviewController  ProjectReviewController                   │
│  TranslationController  WorkspaceController                   │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│                       SERVICES                                │
│                                                             │
│  ┌─────────────────┐    ┌─────────────────┐               │
│  │  ReviewService  │    │ProjectReviewSvc │               │
│  └────────┬────────┘    └────────┬────────┘               │
│           │                      │                         │
│           ▼                      ▼                         │
│  ┌─────────────────┐    ┌─────────────────┐               │
│  │  ReviewPipeline │    │  ProjectIndex   │               │
│  └────────┬────────┘    └────────┬────────┘               │
│           │                      │                         │
│           └──────────┬───────────┘                         │
│                      ▼                                     │
│  ┌─────────────────────────────────────────┐               │
│  │         StaticAnalysisOrchestrator      │               │
│  └──────────────────┬──────────────────────┘               │
│                     │                                      │
│      ┌──────────────┼──────────────┐                      │
│      ▼              ▼              ▼                      │
│  ┌─────────┐   ┌─────────┐   ┌─────────┐                  │
│  │PmdAnalyzer│CheckstyleAnalyzer│AstAnalyzer│              │
│  └─────────┘   └─────────┘   └─────────┘                  │
│                                                     │
│  ┌─────────────────┐    ┌─────────────────┐               │
│  │AiAnalysisService│    │TranslationEngine│               │
│  └────────┬────────┘    └────────┬────────┘               │
│           │                      │                         │
│           ▼                      ▼                         │
│  ┌─────────────────┐    ┌─────────────────┐               │
│  │ SpringAiProvider│    │ SpringAiProvider│               │
│  └─────────────────┘    └─────────────────┘               │
└─────────────────────────────────────────────────────────────┘
```

---

## Part 5: Complete System Data Flow

### Single-File Review Data Flow (Static Only Mode)

```
User
 │
 │ 1. Paste code in Monaco Editor
 │
 ▼
React Frontend (WorkspacePage)
 │
 │ 2. POST /api/v1/reviews
 │    {sourceCode, mode: "STATIC_ONLY", ...}
 │
 ▼
Spring Boot Backend (ReviewController)
 │
 │ 3. Validate source (SourceValidator)
 │
 ▼
ReviewService
 │
 │ 4. Calculate SHA-256 hash
 │    Check for duplicate
 │    Create Review entity
 │
 ▼
ThreadPoolTaskExecutor (Async)
 │
 │ 5. ReviewJobService.run()
 │
 ▼
ReviewPipeline.analyze()
 │
 │ 6. Stage: PARSE
 │    JavaParserService.parse()
 │
 ▼
ParseOutcome (CompilationUnit, diagnostics)
 │
 │ 7. Stage: STATIC
 │    StaticAnalysisOrchestrator.run()
 │
 ▼
StaticAnalysisOrchestrator
 │
 │ 8. Run analyzers in parallel:
 │    - PmdAnalyzer.analyze()
 │    - CheckstyleAnalyzer.analyze()
 │    - AstAnalyzer.analyze()
 │
 ▼
StaticAnalysisResult (List<Finding>)
 │
 │ 9. Deduplicate findings
 │
 ▼
FindingMerger.merge()
 │
 │ 10. Merge and normalize findings
 │
 ▼
AnalysisOutcome
 │
 │ 11. Stage: REPORT
 │    Generate final report
 │
 ▼
ReviewStateService.complete()
 │
 │ 12. Save to ReviewRepository
 │    Save issues to ReviewIssueRepository
 │
 ▼
In-Memory Storage
 │
 │ 13. Polling: Frontend checks status
 │
 ▼
React Frontend (ResultsPanel)
 │
 │ 14. Display issues with severity cards
 │
 ▼
User views results
```

### Single-File Review Data Flow (AI Only Mode)

```
User
 │
 │ 1. Paste code, select AI_ONLY mode
 │
 ▼
React Frontend
 │
 │ 2. POST /api/v1/reviews {mode: "AI_ONLY"}
 │
 ▼
ReviewService
 │
 │ 3. Check AI availability
 │    Show consent dialog if needed
 │
 ▼
ReviewPipeline.analyze()
 │
 │ 4. Stage: PARSE
 │    JavaParserService.parse()
 │
 ▼
ParseOutcome
 │
 │ 5. Stage: CONTEXT
 │    ContextExtractor.build()
 │
 ▼
ContextBundle (code context, structure)
 │
 │ 6. Stage: REDACT
 │    SecretRedactor.redact()
 │
 ▼
Redacted source
 │
 │ 7. Stage: AI
 │    AiAnalysisService.call()
 │
 ▼
PromptBuilder.build()
 │
 │ 8. Build system prompt + user prompt
 │
 ▼
SpringAiProvider.complete()
 │
 │ 9. POST to Gemini API
 │    https://generativelanguage.googleapis.com/...
 │
 ▼
Gemini AI
 │
 │ 10. Process and return JSON
 │
 ▼
AiResult (raw JSON)
 │
 │ 11. Stage: VALIDATE_AI
 │    AiResponseValidator.validate()
 │
 ▼
ValidatedAiResponse
 │
 │ 12. Validate line numbers, code snippets
 │    Reject invalid items
 │
 ▼
FindingMerger.merge()
 │
 │ 13. Merge AI findings
 │
 ▼
AnalysisOutcome
 │
 │ 14. Save to repository
 │
 ▼
Frontend displays results
```

### Single-File Review Data Flow (Hybrid Mode)

```
User
 │
 │ 1. Paste code, select HYBRID mode
 │
 ▼
ReviewPipeline.analyze()
 │
 │ 2. Stage: PARSE
 │    JavaParserService.parse()
 │
 ▼
ParseOutcome
 │
 │ 3. Stage: STATIC
 │    StaticAnalysisOrchestrator.run()
 │    (PMD, Checkstyle, AstAnalyzer)
 │
 ▼
StaticAnalysisResult
 │
 │ 4. Stage: CONTEXT
 │    ContextExtractor.build()
 │    (includes static findings)
 │
 ▼
ContextBundle
 │
 │ 5. Stage: REDACT
 │    SecretRedactor.redact()
 │
 ▼
Redacted source
 │
 │ 6. Stage: AI
 │    AiAnalysisService.call()
 │    (passes static findings to AI)
 │
 ▼
AiResult
 │
 │ 7. Stage: VALIDATE_AI
 │    AiResponseValidator.validate()
 │
 ▼
ValidatedAiResponse
 │
 │ 8. Stage: MERGE
 │    FindingMerger.merge()
 │    (merges static + AI findings)
 │
 ▼
AnalysisOutcome
 │
 │ 9. Deduplicate overlapping findings
 │    Assign provenance (STATIC vs AI vs HYBRID)
 │
 ▼
Final Report
 │
 │ 10. Save and display
 │
 ▼
Frontend shows hybrid results
```

### Project Review Data Flow

```
User
 │
 │ 1. Upload ZIP or import GitHub repo
 │
 ▼
WorkspaceService
 │
 │ 2. Create workspace
 │    Validate files
 │    Extract ZIP if needed
 │
 ▼
ProjectReviewService.submit()
 │
 │ 3. Load workspace
 │    Filter Java files
 │
 ▼
ProjectIndex.build()
 │
 │ 4. Parse all files with JavaParser
 │    Build symbol table
 │    Resolve types and methods
 │    Build call graph
 │
 ▼
ProjectIndex (symbol table, edges)
 │
 │ 5. CrossFileRules.run()
 │    (if not AI_ONLY mode)
 │
 ▼
CrossFileResult (cycles, duplicates, violations)
 │
 │ 6. For each selected file:
 │    Check cache
 │    If miss: ProjectFileReviewer.analyze()
 │
 ▼
ProjectFileReviewer.analyze()
 │
 │ 7. Run static analysis
 │    Chunk file if large
 │    For each chunk:
 │      - Get related context from ProjectIndex
 │      - Call AI with chunk + context
 │      - Validate response
 │    Merge results
 │
 ▼
FileAnalysisResult
 │
 │ 8. Cache successful results
 │
 ▼
ProjectReviewResult
 │
 │ 9. Generate statistics
 │
 ▼
Frontend displays project results
```

### Translation Data Flow

```
User
 │
 │ 1. Select source and target languages
 │    Upload source files
 │
 ▼
TranslationEngine.plan()
 │
 │ 2. Validate request
 │    Check file limits
 │    Generate output paths
 │
 ▼
TranslationJobs.start()
 │
 │ 3. Create Job
 │    Submit to executor
 │
 ▼
For each file:
 │
 │ 4. SecretRedactor.redact()
 │
 ▼
TranslationEngine.translate()
 │
 │ 5. Build input JSON:
 │    - sourceLanguage
 │    - targetLanguage
 │    - source code
 │    - identifierMap (from previous files)
 │    - related module declarations
 │    - project module list
 │
 ▼
SpringAiProvider.complete()
 │
 │ 6. POST to Gemini with translation prompt
 │
 ▼
Gemini AI
 │
 │ 7. Translate code
 │
 ▼
AiResult
 │
 │ 8. Parse and validate response:
 │    - translatedCode
 │    - changes
 │    - dependencies
 │    - warnings
 │    - identifierMap
 │
 ▼
TranslationResult
 │
 │ 9. Update identifier map for next files
 │
 ▼
After all files:
 │
 │ 10. Return complete Job with all results
 │
 ▼
Frontend displays translated code
```

---

## Part 6: Data Storage Architecture

### Storage Types

**1. In-Memory Storage (Primary)**
- ReviewRepository - In-memory review storage
- ReviewIssueRepository - In-memory issue storage
- AiExecutionRepository - In-memory AI execution metadata
- AnalyzerExecutionRepository - In-memory analyzer execution metadata
- WorkspaceService - In-memory workspace cache (LRU)
- TranslationJobs - In-memory job storage

**2. File System Storage (Persistence)**
- ReviewHistory - Single-file reviews saved as JSON files in `~/.verfes/reports`
- No database used (SQLite only for migration utility)

**3. No Database**
- The application does NOT use a database for runtime operations
- All data is in-memory or in local JSON files
- Simplifies deployment and reduces dependencies

### Storage Characteristics

| Storage Type | Purpose | Persistence | Scope |
|--------------|---------|-------------|-------|
| In-Memory Repositories | Runtime data | Lost on restart | Current session |
| Workspace Cache | Project files | Lost on restart/expiry | Current session |
| Translation Jobs | Translation state | Lost on restart/expiry | Current session |
| ReviewHistory (JSON) | Single-file reviews | Persists across restarts | All time |
| No Database | - | - | - |

---

## Part 7: Configuration Architecture

### Configuration Sources (Priority Order)

1. **System Environment Variables** (Highest priority)
2. **.env file in project root** (`../.env`)
3. **.env file in backend directory** (`./.env`)
4. **application.yml defaults** (Lowest priority)

### Configuration File

**File:** `backend/src/main/resources/application.yml`

**Key Sections:**
- `server` - Server address and port
- `spring.application.name` - Application name
- `spring.config.import` - .env file import
- `spring.servlet.multipart` - File upload limits
- `app.version` - Application version
- `app.cors-allowed-origins` - CORS configuration
- `app.limits` - Analysis limits (max chars, lines, etc.)
- `app.static-analysis` - Static analyzer configuration
- `app.history-path` - Review history directory
- `app.review` - Review job configuration
- `app.ai` - AI provider configuration
- `app.evaluation` - Evaluation framework configuration

### Configuration Properties

**File:** `backend/src/main/java/com/codereview/config/AppProperties.java`

**Type-safe configuration records:**
- `Limits` - Source code limits
- `StaticAnalysis` - Analyzer configuration
- `Review` - Review job settings
- `Ai` - AI provider settings
- `Evaluation` - Evaluation settings

---

## Part 8: Error Handling Architecture

### Exception Handling Strategy

**1. Global Exception Handler**
- Location: `backend/src/main/java/com/codereview/exception/GlobalExceptionHandler.java`
- Catches all unhandled exceptions
- Returns consistent error responses

**2. Custom Exceptions**
- `ApiException` - General API errors
- `AiProviderException` - AI provider errors (with Kind enum)
- `AiResponseException` - AI response validation errors

**3. Error Response Format**
```json
{
  "status": 400,
  "code": "INVALID_REQUEST",
  "message": "Detailed error message",
  "details": {}
}
```

### Error Kinds (AiProviderException)

- `NOT_CONFIGURED` - No API key configured
- `INVALID_API_KEY` - API key rejected
- `RATE_LIMITED` - Rate limit exceeded (HTTP 429)
- `TIMEOUT` - Request timed out
- `UNAVAILABLE` - Provider unavailable (HTTP 5xx)
- `INVALID_RESPONSE` - Malformed response
- `OTHER` - Other errors

---

## Part 9: Asynchronous Processing Architecture

### Thread Pool Configuration

**File:** `backend/src/main/java/com/codereview/config/AsyncConfig.java`

**Thread Pools:**
1. **aiExecutor** - AI analysis tasks
2. **reviewExecutor** - Review job tasks
3. **projectExecutor** - Project review tasks
4. **translationExecutor** - Translation tasks

### Async Workflow

```
Request
 │
 ▼
Controller
 │
 ▼
Service.submit()
 │
 ▼
ThreadPoolTaskExecutor.submit()
 │
 ▼
Async Task runs on worker thread
 │
 ├─► Update status to PROCESSING
 ├─► Execute analysis
 ├─► Update progress via StageListener
 └─► Complete with result or error
 │
 ▼
Frontend polls status endpoint
 │
 ▼
Status returned
 │
 ▼
Frontend displays progress
```

### Polling Strategy

**Frontend Polling:**
- Review status: Poll every 1 second
- Translation status: Poll every 700ms
- Health check: Poll every 15 seconds
- Capabilities: Cache for 60 seconds

---

## Part 10: Security Architecture

### Security Measures

**1. API Key Protection**
- API key never exposed to frontend
- Only read from environment variable or .env file
- Never logged or printed

**2. Secret Redaction**
- Best-effort redaction before sending to AI
- Pattern: password, secret, api_key, token
- Applied to string literals assigned to credential-like variables

**3. Input Validation**
- SourceValidator validates source code
- Size limits enforced (max chars, lines, bytes)
- File type validation for uploads
- ZIP bomb protection

**4. File Upload Security**
- Path traversal protection
- Archive entry validation
- Size limits enforced
- Unsafe paths rejected

**5. CORS Configuration**
- Configurable allowed origins
- Default: http://localhost:5173

**6. Rate Limiting**
- Configurable reviews per minute
- Filter-based implementation

### Known Security Limitations

- ⚠️ Source code sent to external AI provider (with consent)
- ⚠️ Best-effort secret redaction (not guaranteed)
- ⚠️ No authentication/authorization
- ⚠️ No encryption at rest (local files)
- ⚠️ No audit logging

---

## Summary

The Verfes system architecture is:

- **Layered:** Clear separation between presentation, API, service, and analysis layers
- **Modular:** Independent analyzers that can be added/removed
- **Asynchronous:** Long-running tasks don't block the API
- **Stateless:** RESTful API design with in-memory state
- **Local-first:** Static analysis runs completely offline
- **AI-enhanced:** Optional AI integration for deeper analysis
- **Simple:** No database, minimal dependencies, easy deployment

The architecture prioritizes:
- **Simplicity** over complexity
- **Performance** over persistence
- **Flexibility** over rigid structure
- **Education** over enterprise features
