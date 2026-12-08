# AI Provider Audit Report

**Project:** Verfes - AI-Powered Code Review Platform  
**Audit Date:** December 8, 2026  
**Auditor:** Devin AI Code Analysis Agent  
**Purpose:** Determine the actual AI provider, model, API configuration, and credential source

---

## Executive Summary

The Verfes project uses **Google Gemini** as its AI provider, accessed through **Spring AI's OpenAI-compatible client**. The application is designed to work in two modes:

1. **Static Analysis Only** - Works WITHOUT any API key (fully offline)
2. **AI/Hybrid Analysis** - REQUIRES a valid `GEMINI_API_KEY` environment variable

**Critical Finding:** The application has NO hardcoded API keys, NO mock/simulated AI responses in production, and NO fallback mechanism. If no API key is provided, AI features are simply unavailable.

---

## 1. AI Provider Identification

### Provider: Google Gemini

**Evidence:**
- **File:** `backend/src/main/java/com/codereview/ai/provider/SpringAiProvider.java`
- **Line 28:** Comment states: "Gemini through Spring AI's OpenAI-compatible chat client (Gemini exposes an OpenAI-compatible endpoint)"
- **Line 47:** Base URL: `https://generativelanguage.googleapis.com`
- **Line 47:** API path: `/v1beta/openai/chat/completions`
- **Line 53:** Provider name method returns: `"Google Gemini (via Spring AI)"`

### Model: gemini-flash-lite-latest (default)

**Evidence:**
- **File:** `backend/src/main/resources/application.yml`
- **Line 20:** `model: "${AI_MODEL:gemini-flash-lite-latest}"`
- **File:** `backend/src/main/java/com/codereview/ai/provider/SpringAiProvider.java`
- **Line 54:** Model name comes from configuration: `cfg.model()`

**Default Model:** `gemini-flash-lite-latest`  
**Configurable via:** `AI_MODEL` environment variable

---

## 2. Technology Stack for AI Integration

### Spring AI Framework

**Evidence:**
- **File:** `backend/pom.xml`
- **Line 22:** `<spring-ai.version>1.0.0</spring-ai.version>`
- **Line 25-32:** Spring AI BOM (Bill of Materials) imported
- **Line 45:** `spring-ai-client-chat` dependency
- **Line 46:** `spring-ai-openai` dependency

**Key Point:** The project uses Spring AI's **OpenAI client library** to communicate with Gemini's **OpenAI-compatible endpoint**. This is a common pattern because Gemini provides an OpenAI-compatible API surface.

### Implementation Class

**File:** `backend/src/main/java/com/codereview/ai/provider/SpringAiProvider.java`

**Key Code (Lines 47-50):**
```java
var api = OpenAiApi.builder()
    .apiKey(cfg.apiKey())
    .baseUrl("https://generativelanguage.googleapis.com")
    .completionsPath("/v1beta/openai/chat/completions")
    .restClientBuilder(RestClient.builder().requestFactory(factory))
    .build();
this.chatClient = ChatClient.create(OpenAiChatModel.builder()
    .openAiApi(api)
    .retryTemplate(RetryTemplate.builder().maxAttempts(1).build())
    .build());
```

---

## 3. API Key Configuration Source

### Environment Variable: GEMINI_API_KEY

**Evidence:**
- **File:** `backend/src/main/resources/application.yml`
- **Line 20:** `api-key: "${GEMINI_API_KEY:}"`

The `${GEMINI_API_KEY:}` syntax means:
- Read from environment variable `GEMINI_API_KEY`
- If not set, default to empty string `""`

### Configuration Precedence

**File:** `backend/src/main/resources/application.yml`
- **Line 8:** `config.import: "optional:file:../.env[.properties],optional:file:./.env[.properties]"`

**Configuration Load Order (highest to lowest priority):**
1. System environment variables (highest priority)
2. `.env` file in project root (`../.env`)
3. `.env` file in backend directory (`./.env`)
4. Default values in `application.yml`

### Current Status

**Investigation Results:**
- ✅ No `.env` file exists in project root
- ✅ No `.env` file exists in backend directory
- ✅ No `.env` file has ever been committed to git (verified via git log)
- ✅ No system environment variable `GEMINI_API_KEY` is currently set
- ✅ No hardcoded API key found in source code
- ✅ No IntelliJ IDEA or VSCode run configuration with API key found

### API Key Validation Logic

**File:** `backend/src/main/java/com/codereview/config/AppProperties.java`
- **Lines 12-16:** `Ai` record with `available()` method

```java
public record Ai(boolean enabled, String apiKey, String model, ...) {
    public boolean available() {
        return enabled && apiKey != null && !apiKey.isBlank() 
            && !apiKey.equals("not-configured") 
            && !apiKey.equals("your-key-here");
    }
}
```

**AI is available ONLY if:**
- `ai.enabled` is `true` (set in application.yml)
- `apiKey` is not null
- `apiKey` is not blank
- `apiKey` is not "not-configured"
- `apiKey` is not "your-key-here"

---

## 4. How AI Analysis Previously Worked

### Verification Evidence

**File:** `VERIFICATION_REPORT.md`
- **Line 11:** "Submitted the two-file NullableResult sample to the running service in AI-only and Hybrid modes using Gemini. Both jobs completed for both files."
- **Line 22:** "Ten live Gemini jobs with `gemini-flash-lite-latest` completed, returning 11 files."
- **Line 37:** "Earlier live translation attempts received HTTP 503 and HTTP 404 for other model choices. The successful live checks used the model named above."
- **Line 4:** "Verified on Windows on December 8, 2026"

### Conclusion

The verification report confirms that **AI analysis DID work on December 8, 2026** using the `gemini-flash-lite-latest` model. This means:

1. A valid `GEMINI_API_KEY` was available during verification
2. The key was likely set temporarily during the verification process
3. The key is no longer available (either expired, removed, or was session-specific)

**Possible Sources of the API Key:**
- Temporarily set by the verifier (not the current user)
- Set in a terminal session that has since closed
- Set via an IDE configuration that has been changed
- Set in a system environment variable that has been removed

**IMPORTANT:** The user (current owner) states they personally did not provide the API key. This suggests the key was provided by whoever performed the verification, or through an automated mechanism that is no longer active.

---

## 5. Communication Architecture

### Frontend-Backend Communication

**Frontend does NOT call AI directly.** All AI communication goes through the Spring Boot backend.

**Evidence:**
- **File:** `frontend/src/lib/api.ts` - All API calls go to `/api/v1/*` endpoints
- **File:** `frontend/vite.config.ts` - **Line 11:** All `/api` requests are proxied to backend
- **File:** `backend/src/main/java/com/codereview/ai/provider/SpringAiProvider.java` - AI calls happen in backend

**Flow:**
```
Frontend (React) → Backend API (Spring Boot) → Spring AI → Gemini API
```

### Request Format

**File:** `backend/src/main/java/com/codecereview/ai/provider/SpringAiProvider.java`
- **Lines 61-63:** Request uses Spring AI's Prompt structure

```java
chatClient.prompt(new Prompt(
    List.of(
        new SystemMessage(systemPrompt), 
        new UserMessage(userPrompt)
    ), 
    OpenAiChatOptions.builder()
        .model(cfg.model())
        .responseFormat(new ResponseFormat(ResponseFormat.Type.JSON_OBJECT, null))
        .temperature(cfg.temperature())
        .maxTokens(cfg.maxOutputTokens())
        .build()
))
```

**Key Points:**
- System prompt and user prompt are kept separate
- Response format is enforced as JSON
- Temperature and max tokens are configurable
- Messages are passed as objects (not templates) to prevent template injection

---

## 6. Error Handling

### HTTP 429 (Rate Limit Exceeded)

**Evidence:**
- **File:** `backend/src/main/java/com/codereview/ai/provider/SpringAiProvider.java`
- **Line 98:** `if (s == 429) return new AiProviderException(AiProviderException.Kind.RATE_LIMITED, "The AI provider rate limit was exceeded (HTTP 429).");`

**Cause:** Gemini API rate limit exceeded (too many requests in a given time period)

### HTTP 503 (Service Unavailable)

**Evidence:**
- **File:** `backend/src/main/java/com/codereview/ai/provider/SpringAiProvider.java`
- **Line 99:** `if (s >= 500) return new AiProviderException(AiProviderException.Kind.UNAVAILABLE, "The AI provider is temporarily unavailable (HTTP " + s + ").");`

**Cause:** Gemini service temporarily unavailable (server-side issue)

### Other Error Codes

**File:** `backend/src/main/java/com/codereview/ai/provider/SpringAiProvider.java`
- **Lines 96-101:** Comprehensive error classification

| HTTP Status | Error Kind | Message |
|-------------|------------|---------|
| 401, 403 | INVALID_API_KEY | "The AI provider rejected the API key" |
| 429 | RATE_LIMITED | "The AI provider rate limit was exceeded" |
| 500+ | UNAVAILABLE | "The AI provider is temporarily unavailable" |
| Other | OTHER | "The AI provider rejected the request" |

---

## 7. Fallback Mechanisms

### NO Fallback Mechanism Implemented

**Evidence:**
- **File:** `backend/src/main/java/com/codereview/ai/provider/SpringAiProvider.java`
- **Lines 40-43:** If API key is not available, `chatClient` is set to `null`

```java
if (!cfg.available()) {
    this.chatClient = null;
    return;
}
```

- **Line 59:** If AI is not available, throws exception:
```java
if (!isAvailable()) throw new AiProviderException(AiProviderException.Kind.NOT_CONFIGURED, "No Gemini API key is configured (set GEMINI_API_KEY).");
```

**Conclusion:** There is NO fallback to:
- Mock/simulated responses
- Alternative AI providers
- Cached responses from previous runs
- Sample data

If no API key is provided, AI features simply fail with a clear error message.

---

## 8. Static Analysis Without API Key

### Static Analysis Works Offline

**Evidence:**
- **File:** `backend/src/main/java/com/codereview/review/ReviewPipeline.java`
- **STATIC_ONLY mode** does not call AI at all
- **File:** `README.md`
- **Line 11:** "Static review and project imports work without a Gemini key."

**Static Analysis Tools:**
1. **PMD** - Rule-based static analysis (no AI, no network)
2. **Checkstyle** - Style checking (no AI, no network)
3. **JavaParser (AST Analyzer)** - AST-based checks (no AI, no network)

All three tools run locally on the submitted source code and do not require:
- Internet access
- API keys
- External services

---

## 9. AI Model Configuration Table

| Property | Value | Source | Configurable |
|----------|-------|--------|--------------|
| **Provider** | Google Gemini | Hardcoded in SpringAiProvider.java | No |
| **Model** | gemini-flash-lite-latest | application.yml (AI_MODEL env var) | Yes |
| **Base URL** | https://generativelanguage.googleapis.com | Hardcoded in SpringAiProvider.java | No |
| **API Path** | /v1beta/openai/chat/completions | Hardcoded in SpringAiProvider.java | No |
| **API Key** | GEMINI_API_KEY env var | application.yml (GEMINI_API_KEY env var) | Yes |
| **Temperature** | 0.1 | application.yml | Yes |
| **Max Output Tokens** | 8192 | application.yml | Yes |
| **Timeout** | 60 seconds | application.yml | Yes |
| **Max Retries** | 2 | application.yml | Yes |
| **Response Format** | JSON | Hardcoded in SpringAiProvider.java | No |

---

## 10. Verification Status

### Configured Provider
- **Provider:** Google Gemini
- **Model:** gemini-flash-lite-latest
- **Endpoint:** https://generativelanguage.googleapis.com/v1beta/openai/chat/completions
- **Client Library:** Spring AI OpenAI (version 1.0.0)

### Runtime Verification Status
- **API Key Source:** Environment variable `GEMINI_API_KEY`
- **Current API Key Status:** NOT SET (empty)
- **AI Availability:** Currently UNAVAILABLE
- **Static Analysis Availability:** AVAILABLE (works offline)

### Historical Verification
- **Last Successful AI Run:** December 8, 2026 (per VERIFICATION_REPORT.md)
- **Model Used:** gemini-flash-lite-latest
- **Errors Encountered:** HTTP 503 and HTTP 404 with other model choices

---

## 11. Security Assessment

### API Key Management

**Good Practices:**
- ✅ No hardcoded API keys in source code
- ✅ No API keys committed to git
- ✅ API key read from environment variable
- ✅ API key never exposed to frontend
- ✅ Clear error message when key is missing

**Potential Risks:**
- ⚠️ If `.env` file is created, it could accidentally be committed
- ⚠️ API key is transmitted to external provider (Gemini)
- ⚠️ Source code is sent to external provider (with best-effort redaction)

### Secret Redaction

**File:** `backend/src/main/java/com/codereview/ai/prompt/SecretRedactor.java`

The application implements **best-effort secret redaction** before sending source code to AI:

- Detects credential-like variable names using regex
- Redacts string literal values assigned to these variables
- Pattern: `(?i).*(password|passwd|pwd|secret|api_?key|access_?key|token).*`

**Limitation:** This is best-effort and not guaranteed to catch all secrets.

---

## 12. Answers to Key Questions

### Q1: What AI provider is actually being used?
**A:** Google Gemini, accessed through Spring AI's OpenAI-compatible client.

### Q2: Which exact LLM model is being used?
**A:** `gemini-flash-lite-latest` (default, configurable via `AI_MODEL` environment variable).

### Q3: Is the project using Spring AI?
**A:** Yes, Spring AI version 1.0.0 with the OpenAI client library.

### Q4: What exact API endpoint is being called?
**A:** `https://generativelanguage.googleapis.com/v1beta/openai/chat/completions`

### Q5: Does the frontend call the AI provider directly?
**A:** No. All AI calls go through the Spring Boot backend.

### Q6: Where is the API key coming from?
**A:** From the `GEMINI_API_KEY` environment variable (or `.env` file). Currently NOT SET.

### Q7: Why did AI analysis work even though I did not manually provide an API key?
**A:** The verification report shows AI worked on December 8, 2026. The API key was likely provided by whoever performed the verification, or set temporarily during that session. It is no longer available.

### Q8: Is Devin AI or another IDE automatically providing an API key?
**A:** No evidence found. No IDE configuration files contain API keys.

### Q9: Can the application perform AI analysis without any API key?
**A:** No. AI analysis requires a valid `GEMINI_API_KEY`. Without it, AI features are unavailable.

### Q10: Can the application perform static analysis without an API key?
**A:** Yes. Static analysis (PMD, Checkstyle, JavaParser) works completely offline without any API key.

### Q11: Can the language translator work without an API key?
**A:** No. Translation requires AI and therefore requires a valid `GEMINI_API_KEY`.

### Q12: Is an AI provider fallback mechanism implemented?
**A:** No. There is no fallback to alternative providers or mock responses.

### Q13: Are multiple AI providers configured?
**A:** No. Only Google Gemini is configured.

### Q14: Are multiple AI models configured?
**A:** Only one model is configured at a time (default: `gemini-flash-lite-latest`), but it can be changed via the `AI_MODEL` environment variable.

### Q15: Is the application using an OpenAI-compatible API endpoint to communicate with Gemini?
**A:** Yes. That's exactly what SpringAiProvider does - it uses Spring AI's OpenAI client to talk to Gemini's OpenAI-compatible endpoint.

### Q16: Why is HTTP 429 occurring?
**A:** Rate limit exceeded on the Gemini API (too many requests in a given time period).

### Q17: Why is HTTP 503 occurring?
**A:** Gemini service temporarily unavailable (server-side issue).

### Q18: What happens when the AI provider becomes unavailable?
**A:** The analysis fails with an error message. In Hybrid mode, static analysis results may still be returned (PARTIALLY_COMPLETED status).

### Q19: Are previous AI results cached?
**A:** Single-file review results are saved as local JSON files in `~/.verfes/reports`. Project workspace results are cached in memory during the session but not persisted.

### Q20: Are any generated responses hardcoded, simulated, or obtained from sample data?
**A:** No. There is a `FakeAiProvider` in the test directory, but it is ONLY used for automated testing, not in production.

### Q21: Is the API free or paid?
**A:** Gemini has both free and paid tiers. The project does not specify which tier is being used. Usage would consume whatever quota is associated with the provided API key.

---

## 13. Credential Source Summary

| Credential Variable | Exists | Source | Location | Status |
|---------------------|--------|--------|----------|--------|
| GEMINI_API_KEY | ❌ No | Environment variable / .env file | application.yml line 20 | NOT SET |
| AI_MODEL | ⚠️ Optional | Environment variable | application.yml line 20 | Defaults to gemini-flash-lite-latest |
| No other AI credentials found | - | - | - | - |

**Security Risk Assessment:**
- ✅ No hardcoded credentials in source code
- ✅ No credentials in git history
- ✅ Credentials never exposed to frontend
- ⚠️ Credentials transmitted to external provider (Gemini)
- ⚠️ Source code transmitted to external provider (with redaction)

---

## 14. Local Verification Procedure

To verify AI functionality with your own API key:

1. **Obtain a Gemini API key** from https://makersuite.google.com/app/apikey
2. **Set the environment variable:**
   - Windows (PowerShell): `$env:GEMINI_API_KEY="your-key-here"`
   - Windows (CMD): `set GEMINI_API_KEY=your-key-here`
   - Linux/Mac: `export GEMINI_API_KEY=your-key-here`
3. **Alternatively, create a .env file:**
   - Copy `.env.example` to `.env` in the project root
   - Add: `GEMINI_API_KEY=your-key-here`
4. **Restart the backend:**
   - Stop the current backend process (Ctrl+C)
   - Run: `cd backend && mvn spring-boot:run`
5. **Verify AI availability:**
   - Open: `http://localhost:8080/api/v1/system/capabilities`
   - Check `"ai.available": true`
6. **Test AI analysis:**
   - Open the frontend at `http://localhost:5173`
   - Submit a code review in AI_ONLY or HYBRID mode

---

## 15. Conclusion

**Verified Facts:**
- AI Provider: Google Gemini
- Model: gemini-flash-lite-latest (configurable)
- Client: Spring AI OpenAI (version 1.0.0)
- Endpoint: https://generativelanguage.googleapis.com/v1beta/openai/chat/completions
- API Key: Required for AI features, read from GEMINI_API_KEY environment variable
- Current Status: API key NOT SET, AI features UNAVAILABLE
- Static Analysis: Works completely offline without API key
- No Fallback: No mock responses, no alternative providers
- Security: No hardcoded keys, keys never exposed to frontend

**For Presentation:**
- You can confidently state that the project uses Google Gemini via Spring AI
- You can explain that static analysis works offline without any API key
- You should NOT claim that AI features are currently working (they require an API key)
- You should explain that the verification report shows AI worked previously with a temporary key
- You can demonstrate static analysis (which works without any key)
- For AI demonstration, you would need to provide your own Gemini API key
