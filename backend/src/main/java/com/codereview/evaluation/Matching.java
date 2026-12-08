package com.codereview.evaluation;

import com.codereview.common.Category;
import com.codereview.common.Finding;
import java.util.*;

/**
 * Matching policy (documented in docs/evaluation): a detected finding matches a ground-truth issue when its line range lies within
 * {@code tolerance} lines of the annotated range AND (its category equals the annotated category OR its rule id is in the annotation's ruleHints).
 * Matching is one-to-one and greedy in annotation order. Unmatched detections are false positives; unmatched annotations are false negatives.
 */
public final class Matching {
  private Matching() {}

  public record Truth(int startLine, int endLine, String category, List<String> ruleHints, String description) {}
  public record Counts(int tp, int fp, int fn, Map<String, int[]> byCategory) {}

  public static Counts match(List<Finding> detected, List<Truth> truth, int tolerance) {
    boolean[] used = new boolean[detected.size()];
    Map<String, int[]> cat = new TreeMap<>();
    int tp = 0, fn = 0;
    for (Truth t : truth) {
      int hit = -1;
      for (int i = 0; i < detected.size() && hit < 0; i++) {
        Finding d = detected.get(i);
        if (used[i]) continue;
        boolean lines = d.startLine <= t.endLine() + tolerance && d.endLine >= t.startLine() - tolerance;
        boolean kind = d.category != null && d.category.name().equalsIgnoreCase(t.category()) || t.ruleHints() != null && t.ruleHints().contains(d.ruleId);
        if (lines && kind) hit = i;
      }
      int[] c = cat.computeIfAbsent(t.category().toUpperCase(), k -> new int[3]);
      if (hit >= 0) { used[hit] = true; tp++; c[0]++; } else { fn++; c[2]++; }
    }
    int fp = 0;
    for (int i = 0; i < detected.size(); i++) if (!used[i]) { fp++; cat.computeIfAbsent(detected.get(i).category.name(), k -> new int[3])[1]++; }
    return new Counts(tp, fp, fn, cat);
  }

  /** Zero denominators yield 0.0 (documented): no detections => precision 0; no annotations => recall 0; P+R=0 => F1 0. */
  public static double precision(int tp, int fp) { return tp + fp == 0 ? 0 : (double) tp / (tp + fp); }
  public static double recall(int tp, int fn) { return tp + fn == 0 ? 0 : (double) tp / (tp + fn); }
  public static double f1(double p, double r) { return p + r == 0 ? 0 : 2 * p * r / (p + r); }
}
