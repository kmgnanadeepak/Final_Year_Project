package com.codereview.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Typed view of the "app.*" configuration (see application.yml for defaults). */
@ConfigurationProperties(prefix = "app")
public record AppProperties(String version, List<String> corsAllowedOrigins, Limits limits, StaticAnalysis staticAnalysis, Review review, Ai ai, Evaluation evaluation) {
  public record Limits(int maxSourceChars, int maxSourceBytes, int maxLines, int maxLineLength, int maxBraceDepth, int maxAstNodes) {}
  public record StaticAnalysis(List<String> enabledAnalyzers, int timeoutSeconds, int maxPoolSize) {}
  public record Review(int workerThreads, int queueCapacity, int reviewsPerMinute, int staleAfterMinutes, int maxStored, int ttlMinutes) {}
  public record Ai(boolean enabled, String apiKey, String model, double temperature, int maxOutputTokens, int timeoutSeconds, int maxRetries, long retryBackoffMs, int maxResponseChars, int fullSourceMaxChars, int contextMaxChars, String promptVersion) {
    public boolean available() {
      return enabled && apiKey != null && !apiKey.isBlank() && !apiKey.equals("not-configured") && !apiKey.equals("your-key-here");
    }
  }
  public record Evaluation(boolean enabled, String datasetPath, long aiDelayMs, int toleranceLines, String minSeverity, int maxStored) {}
}
