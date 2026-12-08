package com.codereview.common;

public enum ValidationStatus { RULE_BASED, AI_SCHEMA_VALIDATED;
  public static ValidationStatus parse(String s) {
    if (s == null) return null;
    try { return valueOf(s.trim().toUpperCase()); } catch (IllegalArgumentException e) { return null; }
  }
}
