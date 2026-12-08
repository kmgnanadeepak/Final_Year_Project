package com.codereview.context;

import java.util.List;

/** Everything the prompt builder needs: the code shown to the model, per-issue context and an explicit list of omitted regions. */
public record ContextBundle(String numberedCode, boolean fullSource, List<IssueContext> issues, List<String> omitted, String structure) {
  public boolean hasOmissions() { return !omitted.isEmpty(); }
}
