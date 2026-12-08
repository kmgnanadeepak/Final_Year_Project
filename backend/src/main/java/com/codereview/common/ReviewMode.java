package com.codereview.common;

public enum ReviewMode { STATIC_ONLY, AI_ONLY, HYBRID;
  public static ReviewMode parse(String s) {
    if (s == null) return null;
    try { return valueOf(s.trim().toUpperCase()); } catch (IllegalArgumentException e) { return null; }
  }
}
