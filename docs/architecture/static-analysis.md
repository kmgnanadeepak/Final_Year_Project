# Static analysis engine

`StaticAnalyzer` (`name()`, `version()`, `analyze(file, fileName, source)`) has three independent implementations:

* **PmdAnalyzer** - PMD 7.7.0 programmatic API (`PMDConfiguration`, `PmdAnalysis`). Ruleset `resources/rulesets/pmd-ruleset.xml`: categories errorprone, bestpractices, performance and security (with noisy rules excluded) plus selected design/complexity/codestyle rules. Priority 1..5 maps to CRITICAL..INFO. Category comes from rule-specific overrides, otherwise the rule's category.
* **CheckstyleAnalyzer** - Checkstyle 10.21.0 (`Checker`, custom `AuditListener`). Config `resources/rulesets/checkstyle-config.xml` (naming, imports, braces, whitespace, method length 50, parameters 5, line length 120, Javadoc as INFO). Checkstyle error -> MEDIUM, warning -> LOW, info -> INFO. Style rules are never categorised as runtime bugs.
* **AstAnalyzer** - JavaParser syntax-tree checks PMD does not cover: integer division by literal zero, String `==`, `<= length/size` loop bounds (heuristic, MODERATE evidence), hard-coded credential by variable name, SQL built by concatenation, unused local variables. (PMD 7.7's `UnusedLocalVariable` did not flag declared-but-unreferenced locals in our harness run; `UnusedAssignment` fires only for overwritten initialisers.)

**Orchestrator** - writes the source to an isolated temp directory (sanitised file name, normalised path check), runs enabled analyzers concurrently on a bounded pool with a per-analyzer timeout, isolates failures (`SUCCESS/FAILED/TIMEOUT` + duration + issue count), assigns stable ids `S-001...`, de-duplicates (same analyzer+rule+position, or overlapping lines with same category and similar description from different analyzers) while preserving provenance, and always deletes the temp directory. Submitted code is parsed/analysed only, never compiled or executed.

SpotBugs is a documented future enhancement (needs bytecode).
