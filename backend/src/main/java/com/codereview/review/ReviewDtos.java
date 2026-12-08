package com.codereview.review;

import com.codereview.common.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** REST contracts. Internal models are never serialised directly. */
public final class ReviewDtos {
  private ReviewDtos() {}

  public record ReviewRequest(@Size(max = 120) String fileName, @Size(max = 20) String language, @NotNull String sourceCode, ReviewMode mode, boolean externalAiConsent) {}
  public record ReviewSubmitted(UUID id, ReviewStatus status, Instant createdAt, boolean deduplicated) {}
  public record StageDto(String name, String state, Long durationMs) {}
  public record ReviewStatusDto(UUID id, ReviewStatus status, String currentStage, String statusMessage, List<StageDto> stages, Instant createdAt, Instant completedAt) {}
  public record IssueDto(String id, String key, String title, Category category, Severity severity, EvidenceStrength evidenceStrength, FindingSource source, String analyzer, String ruleId, int startLine, int endLine,
      Integer startColumn, Integer endColumn, String description, String rootCause, String potentialImpact, String originalCode, String suggestedCode, String correctionScope, String recommendation, String evidence,
      List<String> assumptions, List<String> provenance, ValidationStatus validationStatus) {}
  public record AnalyzerDto(String name, String version, String status, long durationMs, int issueCount, String errorMessage) {}
  public record AiDto(String provider, String model, String promptVersion, Integer inputTokens, Integer outputTokens, long durationMs, String status, String errorMessage, int redactions, List<String> warnings) {}
  public record ReviewDetail(UUID id, String fileName, String language, ReviewMode mode, ReviewStatus status, String statusMessage, String sourceCode, int totalLines, int totalIssues,
      String summary, List<String> recommendations, List<String> limitations, Long analysisDurationMs, String modelName, Instant createdAt, Instant completedAt, Map<String, Integer> severityCounts,
      Map<String, Integer> categoryCounts, Map<String, Integer> sourceCounts, List<IssueDto> issues, List<AnalyzerDto> analyzers, AiDto ai, String noIssuesMessage) {}
}
