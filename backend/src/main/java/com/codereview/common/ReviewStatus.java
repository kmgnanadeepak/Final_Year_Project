package com.codereview.common;

public enum ReviewStatus { PENDING, PROCESSING, COMPLETED, PARTIALLY_COMPLETED, FAILED;
  public static ReviewStatus parse(String s) {
    if (s == null) return null;
    try { return valueOf(s.trim().toUpperCase()); } catch (IllegalArgumentException e) { return null; }
  }
}
