package com.codereview;

import com.codereview.config.AppProperties;
import java.util.List;

/** Shared deterministic test fixtures. */
public final class TestSupport {
  private TestSupport() {}

  public static AppProperties props() {
    return new AppProperties("test", List.of("http://localhost:5173"), new AppProperties.Limits(200_000, 262_144, 5000, 2000, 60, 150_000),
        new AppProperties.StaticAnalysis(List.of("pmd", "checkstyle", "ast"), 60, 4), new AppProperties.Review(2, 20, 1000, 15, 20, 60),
        new AppProperties.Ai(true, "test-key", "test-model", 0.1, 4096, 30, 1, 1, 100_000, 14_000, 24_000, "v1"), new AppProperties.Evaluation(true, "../evaluation", 0, 2, "LOW", 20));
  }

  public static final String BUGGY = """
      import java.io.*;
      import java.util.*;

      public class Buggy {
          public int sum(int[] values) {
              int total = 0;
              int unused = 5;
              for (int i = 0; i <= values.length; i++) {
                  total += values[i];
              }
              return total / 0;
          }

          public String read(String path) {
              try {
                  FileReader reader = new FileReader(path);
                  return String.valueOf(reader.read());
              } catch (Exception e) {
              }
              return null;
          }

          public boolean same(String a) {
              return a == "x";
          }
      }
      """;

  public static final String CLEAN = """
      /** Clean sample. */
      public final class Clean {
          private Clean() { }

          /**
           * Adds numbers.
           *
           * @param a first
           * @param b second
           * @return the sum
           */
          public static int add(int a, int b) {
              return a + b;
          }
      }
      """;
}
