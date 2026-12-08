package com.codereview.staticanalysis;

public record AnalyzerExecution(String analyzer, String version, String status, long durationMs, int issueCount, String errorMessage) {}
