package com.codereview.staticanalysis;

import com.codereview.common.Finding;
import com.codereview.common.FindingTokens;
import com.codereview.config.AppProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

/** Runs enabled analyzers concurrently with timeouts, isolates failures, normalises and de-duplicates the results. */
@Service
public class StaticAnalysisOrchestrator {
  private static final Logger log = LoggerFactory.getLogger(StaticAnalysisOrchestrator.class);
  private final List<StaticAnalyzer> analyzers;
  private final ThreadPoolTaskExecutor executor;
  private final int timeoutSeconds;
  private final Set<String> enabled;

  public StaticAnalysisOrchestrator(List<StaticAnalyzer> analyzers, @Qualifier("analyzerExecutor") ThreadPoolTaskExecutor executor, AppProperties props) {
    this.analyzers = analyzers;
    this.executor = executor;
    this.timeoutSeconds = props.staticAnalysis().timeoutSeconds();
    this.enabled = new HashSet<>(props.staticAnalysis().enabledAnalyzers().stream().map(s -> s.trim().toLowerCase()).toList());
  }

  public List<StaticAnalyzer> activeAnalyzers() {
    return analyzers.stream().filter(a -> enabled.contains(key(a))).toList();
  }

  private static String key(StaticAnalyzer a) { return a.name().toLowerCase().startsWith("javaparser") ? "ast" : a.name().toLowerCase(); }

  public StaticAnalysisResult run(String fileName, String source) {
    Path dir = null;
    try {
      dir = Files.createTempDirectory("review-");
      Path file = dir.resolve(Path.of(fileName).getFileName().toString());
      if (!file.normalize().startsWith(dir)) throw new IOException("Invalid file name");
      Files.writeString(file, source, StandardCharsets.UTF_8);
      Map<StaticAnalyzer, Future<TimedResult>> futures = new LinkedHashMap<>();
      for (StaticAnalyzer a : activeAnalyzers()) futures.put(a, executor.submit(() -> timed(a, file, fileName, source)));
      List<Finding> all = new ArrayList<>();
      List<AnalyzerExecution> execs = new ArrayList<>();
      for (var e : futures.entrySet()) collect(e.getKey(), e.getValue(), all, execs);
      List<Finding> merged = deduplicate(all);
      merged.sort(Comparator.comparingInt((Finding f) -> f.startLine).thenComparing(f -> f.ruleId));
      int n = 1;
      for (Finding f : merged) f.id = String.format("S-%03d", n++);
      return new StaticAnalysisResult(merged, execs);
    } catch (IOException e) {
      log.error("Could not prepare the isolated analysis directory", e);
      return new StaticAnalysisResult(List.of(), activeAnalyzers().stream().map(a -> new AnalyzerExecution(a.name(), a.version(), "FAILED", 0, 0, "Temporary workspace unavailable")).toList());
    } finally {
      cleanup(dir);
    }
  }

  private record TimedResult(List<Finding> findings, long ms) {}

  private TimedResult timed(StaticAnalyzer a, Path file, String fileName, String source) throws Exception {
    long t = System.nanoTime();
    return new TimedResult(a.analyze(file, fileName, source), (System.nanoTime() - t) / 1_000_000);
  }

  private void collect(StaticAnalyzer a, Future<TimedResult> f, List<Finding> all, List<AnalyzerExecution> execs) {
    long start = System.nanoTime();
    try {
      TimedResult r = f.get(timeoutSeconds, TimeUnit.SECONDS);
      all.addAll(r.findings());
      execs.add(new AnalyzerExecution(a.name(), a.version(), "SUCCESS", r.ms(), r.findings().size(), null));
    } catch (TimeoutException e) {
      f.cancel(true);
      execs.add(new AnalyzerExecution(a.name(), a.version(), "TIMEOUT", (System.nanoTime() - start) / 1_000_000, 0, "Analyzer exceeded " + timeoutSeconds + "s"));
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      execs.add(new AnalyzerExecution(a.name(), a.version(), "FAILED", 0, 0, "Interrupted"));
    } catch (ExecutionException e) {
      log.warn("Analyzer {} failed: {}", a.name(), e.getCause().toString());
      execs.add(new AnalyzerExecution(a.name(), a.version(), "FAILED", (System.nanoTime() - start) / 1_000_000, 0, "Analyzer failed: " + e.getCause().getClass().getSimpleName()));
    }
  }

  /** Two static findings are duplicates when their line ranges overlap and they share a rule, or share a category with similar descriptions. */
  static List<Finding> deduplicate(List<Finding> in) {
    List<Finding> kept = new ArrayList<>();
    outer:
    for (Finding f : in) {
      for (Finding k : kept) {
        boolean sameRule = Objects.equals(k.ruleId, f.ruleId) && Objects.equals(k.analyzer, f.analyzer);
        if (k.overlaps(f, 0) && (sameRule && k.startLine == f.startLine && k.startColumn == f.startColumn
            || k.category == f.category && !Objects.equals(k.analyzer, f.analyzer) && FindingTokens.jaccard(k.description, f.description) >= 0.5)) {
          for (String p : f.provenance) if (!k.provenance.contains(p)) k.provenance.add(p);
          continue outer;
        }
      }
      kept.add(f);
    }
    return kept;
  }

  private void cleanup(Path dir) {
    if (dir == null) return;
    try (Stream<Path> s = Files.walk(dir)) {
      s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
    } catch (IOException e) {
      log.warn("Temp cleanup failed for {}", dir.getFileName());
    }
  }
}
