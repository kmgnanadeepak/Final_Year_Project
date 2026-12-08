package com.codereview.ai.provider;

import com.codereview.config.AppProperties;

/** Shared bounded retry policy for both Gemini workflows. */
public record Completion(AiResult result, int attempts) {
  public static Completion call(AiProvider provider, AppProperties.Ai settings, String system, String input) {
    for (int attempt = 1; ; attempt++) {
      try { return new Completion(provider.complete(system, input), attempt); }
      catch (AiProviderException ex) {
        if (!ex.kind().retryable() || attempt > settings.maxRetries()) throw ex;
        long delay = Math.min(30000L, settings.retryBackoffMs() * (1L << Math.min(attempt - 1, 10)));
        try { Thread.sleep(delay); }
        catch (InterruptedException interrupted) {
          Thread.currentThread().interrupt();
          throw new AiProviderException(AiProviderException.Kind.OTHER, "Gemini request interrupted.");
        }
      }
    }
  }
}
