package com.codereview.staticanalysis;

import com.codereview.common.Finding;
import java.util.List;

public record StaticAnalysisResult(List<Finding> findings, List<AnalyzerExecution> executions) {
  public boolean anyFailed() { return executions.stream().anyMatch(e -> !"SUCCESS".equals(e.status())); }
  public boolean allFailed() { return !executions.isEmpty() && executions.stream().noneMatch(e -> "SUCCESS".equals(e.status())); }
}
