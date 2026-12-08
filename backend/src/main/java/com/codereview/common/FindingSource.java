package com.codereview.common;

public enum FindingSource { JAVAPARSER, PMD, CHECKSTYLE, LLM, HYBRID, CROSS_FILE;
  public static FindingSource parse(String s) {
    if (s == null) return null;
    try { return valueOf(s.trim().toUpperCase()); } catch (IllegalArgumentException e) { return null; }
  }
}
