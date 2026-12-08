package com.codereview;

import static org.junit.jupiter.api.Assertions.*;

import com.codereview.ai.response.AiReviewResponse;
import com.codereview.ai.response.ValidatedAiResponse;
import com.codereview.common.*;
import com.codereview.evaluation.Matching;
import com.codereview.review.FindingMerger;
import java.util.*;
import org.junit.jupiter.api.Test;

class MergerAndMatchingTest {
  private final String[] src = "a\nb\nc\nd\ne".split("\n");

  private static Finding f(String id, int s, int e, Category c, String title, String desc, FindingSource src) {
    Finding x = new Finding(); x.id = id; x.startLine = s; x.endLine = e; x.category = c; x.title = title; x.description = desc; x.source = src; x.severity = Severity.MEDIUM; x.analyzer = "PMD"; x.ruleId = "R"; return x;
  }

  @Test void enrichmentKeepsStaticFindingAndMarksHybrid() {
    Finding s = f("S-001", 2, 2, Category.RESOURCE_MANAGEMENT, "Close resource", "Ensure resource closed", FindingSource.PMD);
    var enr = new AiReviewResponse.Enrichment("S-001", "explain", "root", "impact", "fix", "rec", "ev", List.of());
    var out = FindingMerger.merge(List.of(s), new ValidatedAiResponse("sum", Map.of("S-001", enr), List.of(), List.of(), List.of(), List.of()), "m", src);
    assertEquals(1, out.size());
    assertEquals(FindingSource.HYBRID, out.get(0).source);
    assertEquals("PMD", out.get(0).analyzer);
    assertEquals("root", out.get(0).rootCause);
    assertEquals("b", out.get(0).originalCode);
  }

  @Test void overlappingAiFindingOfSameCategoryIsMergedNotDuplicated() {
    Finding s = f("S-001", 2, 2, Category.LOGICAL_BUG, "Compare strings", "Use equals", FindingSource.PMD);
    Finding a = f("A-001", 2, 2, Category.LOGICAL_BUG, "String comparison", "uses == for strings", FindingSource.LLM);
    a.rootCause = "reference equality";
    var out = FindingMerger.merge(List.of(s), new ValidatedAiResponse(null, Map.of(), List.of(a), List.of(), List.of(), List.of()), "m", src);
    assertEquals(1, out.size());
    assertEquals(FindingSource.HYBRID, out.get(0).source);
    assertEquals("reference equality", out.get(0).rootCause);
  }

  @Test void sameLineButUnrelatedIssueIsNotMerged() {
    Finding s = f("S-001", 2, 2, Category.STYLE, "Line length", "line too long", FindingSource.CHECKSTYLE);
    Finding a = f("A-001", 2, 2, Category.SECURITY, "Hardcoded secret", "credential literal", FindingSource.LLM);
    var out = FindingMerger.merge(List.of(s), new ValidatedAiResponse(null, Map.of(), List.of(a), List.of(), List.of(), List.of()), "m", src);
    assertEquals(2, out.size());
  }

  @Test void aiNeverRemovesStaticFindings() {
    Finding s = f("S-001", 1, 1, Category.STYLE, "x", "y", FindingSource.CHECKSTYLE);
    assertEquals(1, FindingMerger.merge(List.of(s), new ValidatedAiResponse("s", Map.of(), List.of(), List.of(), List.of(), List.of()), "m", src).size());
  }

  @Test void metricsFollowDocumentedFormulasAndZeroDenominatorPolicy() {
    assertEquals(0.5, Matching.precision(1, 1), 1e-9);
    assertEquals(1.0 / 3, Matching.recall(1, 2), 1e-9);
    assertEquals(0.4, Matching.f1(0.5, 1.0 / 3), 1e-9);
    assertEquals(0, Matching.precision(0, 0));
    assertEquals(0, Matching.recall(0, 0));
    assertEquals(0, Matching.f1(0, 0));
  }

  @Test void matchingIsOneToOneWithLineToleranceAndCategoryOrRule() {
    Finding d1 = f("1", 10, 10, Category.LOGICAL_BUG, "t", "d", FindingSource.PMD);
    Finding d2 = f("2", 11, 11, Category.LOGICAL_BUG, "t", "d", FindingSource.PMD);
    Finding d3 = f("3", 50, 50, Category.STYLE, "t", "d", FindingSource.PMD);
    var truth = List.of(new Matching.Truth(10, 10, "LOGICAL_BUG", List.of(), "a"), new Matching.Truth(40, 40, "SECURITY", List.of(), "b"));
    var c = Matching.match(List.of(d1, d2, d3), truth, 2);
    assertEquals(1, c.tp());
    assertEquals(2, c.fp());
    assertEquals(1, c.fn());
    var byRule = Matching.match(List.of(d3), List.of(new Matching.Truth(50, 50, "SECURITY", List.of("R"), "x")), 0);
    assertEquals(1, byRule.tp());
  }
}
