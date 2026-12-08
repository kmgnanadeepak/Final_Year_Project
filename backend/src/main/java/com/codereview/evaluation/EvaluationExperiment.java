package com.codereview.evaluation;

import java.time.Instant;
import java.util.UUID;

/** In-memory result of one approach in one experiment run (plain model, no persistence). */
public class EvaluationExperiment {
  public UUID id = UUID.randomUUID();
  public UUID runGroup;
  public String experimentName;
  public String datasetVersion;
  public String reviewMode;
  public String modelName;
  public String promptVersion;
  public int repeats;
  public int truePositives;
  public int falsePositives;
  public int falseNegatives;
  public double precision;
  public double recall;
  public double f1Score;
  public Double f1StdDev;
  public double avgDurationMs;
  public Long inputTokens;
  public Long outputTokens;
  public int filesEvaluated;
  public int filesFailed;
  public String perCategory;
  public String configuration;
  public String limitations;
  public Double explanationQuality;
  public Double correctionCorrectness;
  public String rubricNotes;
  public long executionDurationMs;
  public Instant createdAt = Instant.now();
}
