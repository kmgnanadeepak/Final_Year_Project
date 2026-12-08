package com.codereview.ai.provider;

/** Provider abstraction so further LLM providers can be added without touching the review engine. */
public interface AiProvider {
  String providerName();
  String modelName();
  boolean isAvailable();
  /** Executes one completion. Must map every failure to an {@link AiProviderException} with a meaningful kind. */
  AiResult complete(String systemPrompt, String userPrompt);
}
