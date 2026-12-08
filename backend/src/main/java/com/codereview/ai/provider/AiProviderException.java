package com.codereview.ai.provider;

public class AiProviderException extends RuntimeException {
  public enum Kind { NOT_CONFIGURED, INVALID_API_KEY, RATE_LIMITED, TIMEOUT, UNAVAILABLE, INVALID_RESPONSE, OTHER;
    public boolean retryable() { return this == RATE_LIMITED || this == TIMEOUT || this == UNAVAILABLE; } }

  private final Kind kind;
  public AiProviderException(Kind kind, String message) { super(message); this.kind = kind; }
  public Kind kind() { return kind; }
}
