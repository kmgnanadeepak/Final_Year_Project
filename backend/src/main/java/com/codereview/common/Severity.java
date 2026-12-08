package com.codereview.common;

public enum Severity { CRITICAL, HIGH, MEDIUM, LOW, INFO;
  public static Severity parse(String s) {
    if (s == null) return null;
    try { return valueOf(s.trim().toUpperCase()); } catch (IllegalArgumentException e) { return null; }
  }
}
