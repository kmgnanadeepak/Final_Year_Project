# Hybrid review engine

| Mode | Steps |
|---|---|
| STATIC_ONLY | validate -> parse -> static analyzers -> report (no LLM) |
| AI_ONLY | validate -> parse (diagnostics only) -> redact -> context -> LLM -> validate -> report (no PMD/Checkstyle) |
| HYBRID (default) | validate -> parse -> static -> context -> LLM -> validate -> merge -> report |

Stages are tracked by the review worker as they really start/finish and returned by `/status`; there are no simulated percentages.

**Status:** `COMPLETED`; `PARTIALLY_COMPLETED` (AI failed but static results exist, an analyzer failed/timed out, or syntax errors); `FAILED` (AI-only failure, all analyzers failed, nothing usable). A review still active after `stale-after-minutes` is reported FAILED; after a restart nothing is left to recover (in-memory).

## Merge and de-duplication (`FindingMerger`)
1. Static findings are never removed. An AI enrichment (matched by stable id) fills explanation, root cause, impact, suggested code, recommendation and evidence, and the finding's source becomes `HYBRID` (analyzer and rule id stay PMD/Checkstyle/AST).
2. An AI *additional* finding is merged into an existing finding only if the line ranges overlap (1-line tolerance) **and** (same category outside the low-signal set STYLE/CODE_SMELL/BEST_PRACTICE/MAINTAINABILITY **or** token-Jaccard similarity of descriptions/titles >= 0.25). Same line alone never merges.
3. Otherwise it is kept as `A-001...` with `source=LLM`, clearly labelled as a potential AI finding.
4. Sorted by severity then line.

Corrections are line-range replacements. The UI offers copy, download, diff, preview-of-corrected-file and an explicit "Apply to editor" that refuses when the editor text no longer matches the analysed lines.
