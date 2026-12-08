package com.codereview.review;

import static com.codereview.review.ReviewDtos.*;

import com.codereview.ai.AiAnalysisService;
import com.codereview.common.*;
import com.codereview.config.AppProperties;
import com.codereview.exception.ApiException;
import com.codereview.validation.SourceValidator;
import com.codereview.validation.ValidatedSource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

/** Submits work to the pipeline and reads immutable reports for finished jobs. */
@Service
public class ReviewService {
  private final ReviewRepository reviews;
  private final ReviewHistory history;
  private final SourceValidator validator;
  private final ReviewJobService jobs;
  private final ReviewStateService state;
  private final AiAnalysisService ai;
  private final ThreadPoolTaskExecutor executor;
  private final Duration staleAfter;

  public ReviewService(ReviewRepository reviews, ReviewHistory history, SourceValidator validator, ReviewJobService jobs, ReviewStateService state, AiAnalysisService ai, @Qualifier("reviewExecutor") ThreadPoolTaskExecutor executor, AppProperties props) {
    this.history = history; this.reviews = reviews; this.validator = validator; this.jobs = jobs; this.state = state; this.ai = ai; this.executor = executor;
    this.staleAfter = Duration.ofMinutes(props.review().staleAfterMinutes());
  }

  public ReviewSubmitted submit(ReviewRequest req) {
    ValidatedSource src = validator.validate(req.fileName(), req.language(), req.sourceCode());
    ReviewMode mode = req.mode() == null ? ReviewMode.HYBRID : req.mode();
    if (mode != ReviewMode.STATIC_ONLY) {
      if (!req.externalAiConsent()) throw new ApiException(HttpStatus.BAD_REQUEST, "AI_CONSENT_REQUIRED", "AI and hybrid analysis send the submitted source (with obvious credentials redacted on a best-effort basis) to an external AI provider. Set externalAiConsent=true to proceed.");
      if (!ai.available()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_NOT_CONFIGURED", "No AI provider is configured on the server (GEMINI_API_KEY). Static-only analysis is still available.");
    }
    String hash = sha256(src.sourceCode());
    var existing = reviews.findActiveByHash(src.fileName(), hash, mode);
    if (existing.isPresent()) return new ReviewSubmitted(existing.get().id, existing.get().status, existing.get().createdAt, true);
    Review r = new Review();
    r.fileName = src.fileName(); r.reviewMode = mode; r.sourceCode = src.sourceCode(); r.sourceCodeHash = hash; r.totalLines = src.totalLines();
    reviews.save(r);
    try {
      executor.execute(() -> jobs.run(r.id));
    } catch (TaskRejectedException e) {
      state.fail(r.id, "The server is busy. Please retry shortly.");
      throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "SERVER_BUSY", "Too many reviews are queued. Please retry shortly.");
    }
    return new ReviewSubmitted(r.id, r.status, r.createdAt, false);
  }

  public ReviewStatusDto status(UUID id) {
    synchronized (state) {
      var active = active(id);
      if (active.isPresent()) return ReviewMapper.status(active.get());
      return history.status(id).orElseThrow(ReviewService::missing);
    }
  }

  public ReviewDetail detail(UUID id) {
    synchronized (state) {
      if (active(id).isPresent()) throw new ApiException(HttpStatus.CONFLICT, "REVIEW_NOT_READY", "The review is still being processed.");
      return history.detail(id).orElseThrow(ReviewService::missing);
    }
  }

  public List<IssueDto> issues(UUID id, String severity, String category, String source, String q, String sort) {
    var s = detail(id).issues().stream().filter(i -> severity == null || i.severity().name().equalsIgnoreCase(severity)).filter(i -> category == null || i.category().name().equalsIgnoreCase(category))
        .filter(i -> source == null || i.source().name().equalsIgnoreCase(source))
        .filter(i -> q == null || q.isBlank() || java.util.stream.Stream.of(i.title(), i.description(), i.ruleId(), i.rootCause()).anyMatch(t -> t != null && t.toLowerCase().contains(q.toLowerCase())));
    var cmp = "line".equalsIgnoreCase(sort) ? java.util.Comparator.comparingInt(IssueDto::startLine) : java.util.Comparator.comparingInt((IssueDto i) -> i.severity().ordinal()).thenComparingInt(IssueDto::startLine);
    return s.sorted(cmp).toList();
  }

  /** A review that is still active long after submission (worker died) is reported as failed instead of polling forever. */
  private java.util.Optional<Review> active(UUID id) {
    var active = reviews.findById(id).filter(Review::isActive);
    if (active.isPresent() && active.get().createdAt.plus(staleAfter).isBefore(Instant.now())) {
      state.fail(id, "Timed out: the review did not finish in time.");
      return java.util.Optional.empty();
    }
    return active;
  }

  public void delete(UUID id) { state.delete(id); }
  public int clear() { return state.clear(); }

  static ApiException missing() {
    return new ApiException(HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND", "Review not found.");
  }

  static String sha256(String s) {
    try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))); }
    catch (Exception e) { throw new IllegalStateException(e); }
  }
}
