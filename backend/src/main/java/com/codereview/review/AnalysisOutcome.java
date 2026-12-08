package com.codereview.review;

import com.codereview.common.Finding;
import com.codereview.common.ReviewStatus;
import com.codereview.parser.ParseOutcome;
import com.codereview.staticanalysis.AnalyzerExecution;
import java.util.List;

/** Pure result of one analysis run (no persistence). Shared by the async review job and the evaluation runner. */
public record AnalysisOutcome(ReviewStatus status, String statusMessage, List<Finding> findings, String summary, List<String> recommendations, List<String> limitations,
    List<AnalyzerExecution> analyzers, AiRun ai, ParseOutcome parse, long durationMs) {
  /** AI execution facts; {@code attempted=false} for static-only. */
  public record AiRun(boolean attempted, String status, String provider, String model, String promptVersion, Integer inputTokens, Integer outputTokens, long durationMs, String errorMessage, int redactions, List<String> warnings) {
    public static AiRun notRun() { return new AiRun(false, "NOT_RUN", null, null, null, null, null, 0, null, 0, List.of()); }
  }
}
