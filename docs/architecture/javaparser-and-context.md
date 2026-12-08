# JavaParser and AST context extraction

`JavaParserService` parses with `LanguageLevel.JAVA_21`, returns either a `CompilationUnit` plus `StructureSummary` (package, imports, types, methods with line ranges, loops, conditionals, try blocks, node count) or diagnostics `{message, line, column, detail}`. **Parsing is not compilation**: a successful parse says nothing about types, symbols or behaviour. On syntax errors the review reports CRITICAL `SYNTAX` findings, skips the analyzers that need an AST, and states the limitation.

`ContextExtractor` builds, for every finding: surrounding lines (+-3), containing class/method, return type and parameters, variables used on the affected lines, exception-handling context (enclosing try/catch, empty catches, finally, resources), method calls, relevant imports and the analyzer's rule description. Original line numbers are preserved in numbered code (`  12| ...`).

Size handling (`app.ai.full-source-max-chars` 14000, `context-max-chars` 24000): small files are sent whole; larger files get the header + fields + the methods containing findings first, then other methods while space remains. Everything skipped is listed in `omitted` and surfaced as a review limitation - nothing is silently truncated.
