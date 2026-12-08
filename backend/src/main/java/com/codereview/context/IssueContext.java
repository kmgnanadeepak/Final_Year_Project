package com.codereview.context;

import java.util.List;

/** AST-derived context for one static finding; line numbers always refer to the original source. */
public record IssueContext(String issueId, int startLine, int endLine, String snippet, String containingClass, String containingMethod, String returnType, List<String> parameters,
    List<String> relevantImports, List<String> variables, List<String> exceptionContext, List<String> methodCalls, String ruleDescription) {}
