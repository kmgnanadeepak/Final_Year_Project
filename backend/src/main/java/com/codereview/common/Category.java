package com.codereview.common;

public enum Category { SYNTAX, LOGICAL_BUG, RUNTIME_ERROR, SECURITY, PERFORMANCE, CODE_SMELL, STYLE, MAINTAINABILITY, RESOURCE_MANAGEMENT, BEST_PRACTICE;
  public static Category parse(String s) {
    if (s == null) return null;
    try { return valueOf(s.trim().toUpperCase()); } catch (IllegalArgumentException e) { return null; }
  }
}
