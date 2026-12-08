package com.codereview.review;

import com.codereview.common.ReviewMode;
import com.codereview.common.ReviewStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** In-memory model of the review currently being processed or displayed (no persistence). Mutable fields are written by the worker thread and read by pollers, hence volatile. */
public class Review {
  public final UUID id = UUID.randomUUID();
  public final Instant createdAt = Instant.now();
  public String fileName;
  public ReviewMode reviewMode;
  public String sourceCode;
  public String sourceCodeHash;
  public int totalLines;
  public volatile ReviewStatus status = ReviewStatus.PENDING;
  public volatile String currentStage;
  public volatile Instant completedAt;
  public volatile Long analysisDurationMs;
  public volatile String statusMessage;
  public volatile AnalysisOutcome outcome;
  /** Finished stages as {name, durationMs}; copy-on-write so pollers never see a half-updated list. */
  public final List<Object[]> finishedStages = new java.util.concurrent.CopyOnWriteArrayList<>();

  public boolean isActive() { return status == ReviewStatus.PENDING || status == ReviewStatus.PROCESSING; }
  public List<Object[]> stagesSnapshot() { return new ArrayList<>(finishedStages); }
}
