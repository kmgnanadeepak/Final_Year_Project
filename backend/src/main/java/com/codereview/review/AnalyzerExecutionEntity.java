package com.codereview.review;

import java.util.UUID;

public class AnalyzerExecutionEntity {
  public UUID id = UUID.randomUUID();
  public UUID reviewId;
  public String analyzerName;
  public String analyzerVersion;
  public String executionStatus;
  public long durationMs;
  public int issueCount;
  public String errorMessage;
}
