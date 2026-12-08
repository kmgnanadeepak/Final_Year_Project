package com.codereview.common;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Token-set Jaccard similarity used for description-similarity checks during deduplication. */
public final class FindingTokens {
  private FindingTokens() {}

  public static Set<String> tokens(String text) {
    if (text == null) return Set.of();
    Set<String> t = new HashSet<>();
    Arrays.stream(text.toLowerCase().split("[^a-z0-9]+")).filter(s -> s.length() > 3).forEach(t::add);
    return t;
  }

  public static double jaccard(String a, String b) {
    Set<String> x = tokens(a), y = tokens(b);
    if (x.isEmpty() || y.isEmpty()) return 0;
    Set<String> inter = new HashSet<>(x);
    inter.retainAll(y);
    Set<String> union = new HashSet<>(x);
    union.addAll(y);
    return (double) inter.size() / union.size();
  }
}
