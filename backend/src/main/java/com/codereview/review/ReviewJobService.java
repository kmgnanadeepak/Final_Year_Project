package com.codereview.review;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Runs one review on a worker thread and records real stage progress. */
@Service
public class ReviewJobService {
  private static final Logger log = LoggerFactory.getLogger(ReviewJobService.class);
  private final ReviewRepository reviews;
  private final ReviewPipeline pipeline;
  private final ReviewStateService state;

  public ReviewJobService(ReviewRepository reviews, ReviewPipeline pipeline, ReviewStateService state) { this.reviews = reviews; this.pipeline = pipeline; this.state = state; }

  public void run(UUID id) {
    Review r = reviews.findById(id).orElse(null);
    if (r == null) return;
    state.markProcessing(id);
    try {
      AnalysisOutcome o = pipeline.analyze(r.fileName, r.sourceCode, r.reviewMode, new StageListener() {
        @Override public void started(String s) { state.stageStarted(id, s); }
        @Override public void finished(String s, long ms) { state.stageFinished(id, s, ms); }
      });
      state.complete(id, o);
    } catch (Exception e) {
      log.error("Review {} failed unexpectedly: {}", id, e.getClass().getSimpleName(), e);
      state.fail(id, "The analysis failed unexpectedly. See server logs for the error type.");
    }
  }
}
