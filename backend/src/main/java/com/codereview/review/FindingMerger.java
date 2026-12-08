package com.codereview.review;

import com.codereview.ai.response.AiReviewResponse;
import com.codereview.ai.response.ValidatedAiResponse;
import com.codereview.common.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Merges deterministic static findings with validated AI output.
 * Static findings are never removed. AI enrichments are attached to their static finding (source becomes HYBRID).
 * An AI "additional" finding is merged into an existing finding only if line ranges overlap (1-line tolerance) AND
 * (same category outside the low-signal categories OR similar description tokens). Same-line alone never merges.
 */
public final class FindingMerger {
  private static final Set<Category> LOW_SIGNAL = EnumSet.of(Category.STYLE, Category.CODE_SMELL, Category.BEST_PRACTICE, Category.MAINTAINABILITY);
  private static final double SIMILARITY = 0.25;

  private FindingMerger() {}

  public static List<Finding> merge(List<Finding> statics, ValidatedAiResponse ai, String model, String[] lines) {
    List<Finding> result = new ArrayList<>(statics);
    result.forEach(f -> f.originalCode = excerpt(lines, f.startLine, f.endLine));
    if (ai != null) {
      for (Finding f : statics) {
        AiReviewResponse.Enrichment e = ai.enrichments().get(f.id);
        if (e != null) enrich(f, e, model);
      }
      int n = 1;
      for (Finding a : ai.additionalFindings()) {
        a.originalCode = excerpt(lines, a.startLine, a.endLine);
        Finding match = result.stream().filter(x -> same(x, a)).findFirst().orElse(null);
        if (match == null) { a.id = "A-" + String.format("%03d", n++); result.add(a); continue; }
        if (match.source != FindingSource.LLM) {
          match.source = FindingSource.HYBRID;
          match.provenance.add("LLM:" + model + " (independently reported the same issue)");
          if (match.rootCause == null) { match.rootCause = a.rootCause; match.potentialImpact = a.potentialImpact; match.recommendation = a.recommendation; match.suggestedCode = a.suggestedCode; match.assumptions.addAll(a.assumptions); }
        }
      }
    }
    result.sort(Comparator.comparingInt((Finding f) -> f.severity.ordinal()).thenComparingInt(f -> f.startLine).thenComparing(f -> f.id));
    return result;
  }

  static boolean same(Finding existing, Finding ai) {
    if (!existing.overlaps(ai, 1)) return false;
    boolean sameCategory = existing.category == ai.category && !LOW_SIGNAL.contains(ai.category);
    double sim = Math.max(FindingTokens.jaccard(existing.description, ai.description + " " + ai.title), FindingTokens.jaccard(existing.title, ai.title));
    return sameCategory || sim >= SIMILARITY;
  }

  private static void enrich(Finding f, AiReviewResponse.Enrichment e, String model) {
    String ruleMessage = f.description;
    if (e.explanation() != null) f.description = e.explanation();
    f.rootCause = e.rootCause();
    f.potentialImpact = e.potentialImpact();
    f.suggestedCode = blankToNull(e.suggestedCode());
    f.recommendation = e.recommendation();
    f.evidence = (f.evidence == null ? "" : f.evidence + " | ") + "Rule message: " + ruleMessage + (e.evidence() == null ? "" : " | AI evidence: " + e.evidence());
    f.assumptions.addAll(e.assumptions() == null ? List.of() : e.assumptions());
    f.source = FindingSource.HYBRID;
    f.provenance.add("LLM:" + model + " (explanation)");
  }

  static String excerpt(String[] lines, int from, int to) {
    StringBuilder sb = new StringBuilder();
    for (int i = Math.max(1, from); i <= to && i <= lines.length; i++) sb.append(lines[i - 1]).append('\n');
    String s = sb.toString().stripTrailing();
    return s.length() > 2000 ? s.substring(0, 2000) + "\n..." : s;
  }

  private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s; }
}
