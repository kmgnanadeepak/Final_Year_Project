package com.codereview.review;

import java.util.UUID;

public class AiExecutionEntity {
  public UUID id = UUID.randomUUID();
  public UUID reviewId;
  public String provider;
  public String model;
  public String promptVersion;
  public Integer inputTokens;
  public Integer outputTokens;
  public long executionDurationMs;
  public String status;
  public String errorMessage;
  public int redactions;
  public String warnings;
}
