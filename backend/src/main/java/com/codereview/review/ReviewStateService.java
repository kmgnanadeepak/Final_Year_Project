package com.codereview.review;

import com.codereview.common.ReviewStatus;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** State transitions of the in-memory review. Writers are worker threads; fields are volatile so pollers see consistent values. */
@Service
public class ReviewStateService {
  private final ReviewRepository reviews;

  private final ReviewHistory history;

  public ReviewStateService(ReviewRepository reviews, ReviewHistory history) {
    this.reviews = reviews;
    this.history = history;
  }

  public synchronized void markProcessing(UUID id) { reviews.findById(id).filter(Review::isActive).ifPresent(r -> r.status = ReviewStatus.PROCESSING); }
  public void stageStarted(UUID id, String stage) { reviews.findById(id).ifPresent(r -> r.currentStage = stage); }
  public void stageFinished(UUID id, String stage, long ms) { reviews.findById(id).ifPresent(r -> r.finishedStages.add(new Object[] {stage, ms})); }

  public synchronized void complete(UUID id, AnalysisOutcome o) {
    finish(id, o, o.status(), o.statusMessage());
  }

  public synchronized void fail(UUID id, String message) {
    finish(id, null, ReviewStatus.FAILED, message);
  }

  public synchronized void delete(UUID id) {
    if (history.delete(id) == 0) throw ReviewService.missing();
    reviews.remove(id);
  }

  public synchronized int clear() {
    int count = history.clear();
    reviews.removeFinished();
    return count;
  }

  private void finish(UUID id, AnalysisOutcome outcome, ReviewStatus status, String message) {
    reviews.findById(id).filter(Review::isActive).ifPresent(r -> {
      r.outcome = outcome;
      r.statusMessage = message;
      r.currentStage = null;
      r.completedAt = Instant.now();
      r.analysisDurationMs = outcome == null ? null : outcome.durationMs();
      r.status = status;
      history.save(r);
    });
  }
}
