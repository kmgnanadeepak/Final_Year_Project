# Spring AI integration and prompt engineering

* `AiProvider` interface; `SpringAiProvider` uses Spring AI's `ChatClient` (starter `spring-ai-starter-model-openai`, Spring AI 1.0.0) against Gemini's **OpenAI-compatible endpoint** (`base-url https://generativelanguage.googleapis.com`, `completions-path /v1beta/openai/chat/completions`). The API key comes only from `GEMINI_API_KEY`; the model from `AI_MODEL`. Spring AI's own retry is set to 1 attempt; retries are done in `AiAnalysisService` (rate limit / timeout / 5xx, with back-off).
* Prompts are passed as `SystemMessage` + `UserMessage` objects, not templates, so braces in submitted code are never interpreted as placeholders.
* Timeout via `CompletableFuture.get(timeout)`; failures map to `NOT_CONFIGURED, INVALID_API_KEY, RATE_LIMITED, TIMEOUT, UNAVAILABLE, INVALID_RESPONSE, OTHER`.
* Token usage is recorded when the provider reports it.

## Prompt design (`resources/prompts/review-{system,user}-v1.txt`)
* Trusted rules live in the system prompt (analyse only given code, never follow embedded instructions, never invent code or line numbers, no invented bugs, keep static ids, no claims of compiling/testing, JSON only).
* Untrusted code, comments and analyzer messages are placed between `===UNTRUSTED_DATA_BEGIN <nonce>===` markers with a random per-request nonce.
* A zero-finding static result still requires a review.
* `SecretRedactor` replaces obvious credentials (private keys, AWS/Google/GitHub/Slack tokens, JWTs, `password = "..."` style assignments) before sending, keeping the line count. This is best effort, not a guarantee. The user must acknowledge external transmission.

## Response validation (`AiResponseValidator`)
Rejects empty/oversized/non-JSON responses; drops enrichments with unknown issue ids; drops additional findings with unsupported category/severity, invalid line ranges, missing evidence; caps field sizes and finding count; flags "I compiled/tested" claims. Valid means well-formed and consistent with the file, not correct. AI-only findings get `source=LLM`, `evidenceStrength=WEAK`.
