package com.codereview.ai.response;

import com.codereview.common.Finding;
import java.util.List;
import java.util.Map;

/** AI output after structural validation. Valid means "well-formed and consistent with the source", not "correct". */
public record ValidatedAiResponse(String summary, Map<String, AiReviewResponse.Enrichment> enrichments, List<Finding> additionalFindings, List<String> recommendations, List<String> limitations, List<String> warnings) {}
