package com.codereview.ai.provider;

public record AiResult(String text, Integer inputTokens, Integer outputTokens, String provider, String model, long durationMs) {}
