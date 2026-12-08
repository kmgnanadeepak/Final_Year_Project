package com.codereview.common;

public enum EvidenceStrength { STRONG, MODERATE, WEAK;
  public static EvidenceStrength parse(String s) {
    if (s == null) return null;
    try { return valueOf(s.trim().toUpperCase()); } catch (IllegalArgumentException e) { return null; }
  }
}
