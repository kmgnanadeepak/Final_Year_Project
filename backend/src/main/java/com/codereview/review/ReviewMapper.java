package com.codereview.review;

import static com.codereview.review.ReviewDtos.*;

import com.codereview.common.*;
import java.util.*;
import java.util.function.Function;

/** Maps the in-memory review and its analysis outcome to REST DTOs. */
public final class ReviewMapper {
  private ReviewMapper() {}

  static List<String> stagesFor(ReviewMode m) {
    return switch (m) {
      case STATIC_ONLY -> List.of(ReviewPipeline.S_VALIDATE, ReviewPipeline.S_PARSE, ReviewPipeline.S_STATIC, ReviewPipeline.S_REPORT);
      case AI_ONLY -> List.of(ReviewPipeline.S_VALIDATE, ReviewPipeline.S_PARSE, ReviewPipeline.S_CONTEXT, ReviewPipeline.S_AI, ReviewPipeline.S_VALIDATE_AI, ReviewPipeline.S_REPORT);
      case HYBRID -> List.of(ReviewPipeline.S_VALIDATE, ReviewPipeline.S_PARSE, ReviewPipeline.S_STATIC, ReviewPipeline.S_CONTEXT, ReviewPipeline.S_AI, ReviewPipeline.S_VALIDATE_AI, ReviewPipeline.S_REPORT);
    };
  }

  static ReviewStatusDto status(Review r) {
    Map<String, Long> done = new HashMap<>();
    for (Object[] s : r.stagesSnapshot()) done.put((String) s[0], (Long) s[1]);
    boolean finished = !r.isActive();
    String current = r.currentStage;
    List<StageDto> st = stagesFor(r.reviewMode).stream().map(n -> done.containsKey(n) ? new StageDto(n, "DONE", done.get(n))
        : n.equals(current) && !finished ? new StageDto(n, "ACTIVE", null) : new StageDto(n, finished ? "SKIPPED" : "PENDING", null)).toList();
    return new ReviewStatusDto(r.id, r.status, current, r.statusMessage, st, r.createdAt, r.completedAt);
  }

  public static IssueDto issue(Finding f) {
    return new IssueDto(f.id, f.id, f.title, f.category, f.severity, f.evidenceStrength, f.source, f.analyzer, f.ruleId, f.startLine, f.endLine, f.startColumn, f.endColumn, f.description, f.rootCause,
        f.potentialImpact, f.originalCode, f.suggestedCode, f.suggestedCode == null ? null : "LINE_RANGE_SNIPPET", f.recommendation, f.evidence, List.copyOf(f.assumptions), List.copyOf(f.provenance), f.validationStatus);
  }

  static ReviewDetail detail(Review r) {
    AnalysisOutcome o = r.outcome;
    List<IssueDto> issues = o == null ? List.of() : o.findings().stream().sorted(Comparator.comparingInt((Finding f) -> f.severity.ordinal()).thenComparingInt(f -> f.startLine)).map(ReviewMapper::issue).toList();
    boolean done = r.status == ReviewStatus.COMPLETED || r.status == ReviewStatus.PARTIALLY_COMPLETED;
    var ai = o == null || !o.ai().attempted() ? null : new AiDto(o.ai().provider(), o.ai().model(), o.ai().promptVersion(), o.ai().inputTokens(), o.ai().outputTokens(), o.ai().durationMs(), o.ai().status(), o.ai().errorMessage(), o.ai().redactions(), o.ai().warnings());
    return new ReviewDetail(r.id, r.fileName, "java", r.reviewMode, r.status, r.statusMessage, r.sourceCode, r.totalLines, issues.size(), o == null ? null : o.summary(), o == null ? List.of() : o.recommendations(),
        o == null ? List.of() : o.limitations(), o == null ? null : o.durationMs(), o == null ? null : o.ai().model(), r.createdAt, r.completedAt, count(issues, d -> d.severity().name()), count(issues, d -> d.category().name()),
        count(issues, d -> d.source().name()), issues, o == null ? List.of() : o.analyzers().stream().map(a -> new AnalyzerDto(a.analyzer(), a.version(), a.status(), a.durationMs(), a.issueCount(), a.errorMessage())).toList(), ai,
        done && issues.isEmpty() ? "No issues were detected by the selected analysis methods. This does not guarantee that the code is free of bugs." : null);
  }

  private static Map<String, Integer> count(List<IssueDto> l, Function<IssueDto, String> f) {
    Map<String, Integer> m = new TreeMap<>();
    l.forEach(d -> m.merge(f.apply(d), 1, Integer::sum));
    return m;
  }
}
