package com.codereview.parser;

import com.github.javaparser.ast.CompilationUnit;
import java.util.List;

/** Result of a JavaParser run. {@code unit} is only set when parsing succeeded. Parsing is not semantic compilation. */
public record ParseOutcome(boolean success, CompilationUnit unit, List<ParseDiagnostic> diagnostics, StructureSummary structure) {
  public static ParseOutcome skipped() { return new ParseOutcome(false, null, List.of(), null); }
}
