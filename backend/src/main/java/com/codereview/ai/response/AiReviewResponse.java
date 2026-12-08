package com.codereview.ai.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/** Wire format expected from the LLM (see prompts/review-system-v1.txt). Everything is untrusted until validated. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiReviewResponse(String summary, List<Enrichment> staticFindingEnrichments, List<Additional> additionalFindings, List<String> recommendations, List<String> limitations) {
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Enrichment(String issueId, String explanation, String rootCause, String potentialImpact, String suggestedCode, String recommendation, String evidence, List<String> assumptions) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Additional(String title, String category, String severity, Integer startLine, Integer endLine, String description, String rootCause, String potentialImpact, String suggestedCode,
      String recommendation, String evidence, List<String> assumptions) {}
}
