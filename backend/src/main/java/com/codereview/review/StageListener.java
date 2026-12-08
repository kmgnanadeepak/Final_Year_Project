package com.codereview.review;

/** Receives real stage transitions from the pipeline (used for status polling). */
public interface StageListener {
  StageListener NOOP = new StageListener() { public void started(String s) {} public void finished(String s, long ms) {} };
  void started(String stage);
  void finished(String stage, long durationMs);
}
