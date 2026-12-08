package com.codereview.evaluation;

import com.codereview.ai.AiAnalysisService;
import com.codereview.common.*;
import com.codereview.config.AppProperties;
import com.codereview.exception.ApiException;
import com.codereview.review.AnalysisOutcome;
import com.codereview.review.ReviewPipeline;
import com.codereview.review.StageListener;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Runs the controlled static-only vs AI-only vs hybrid experiment over evaluation/datasets with evaluation/ground-truth annotations. Results are always measured, never pre-filled. */
@Service
public class EvaluationService {
  private static final Logger log = LoggerFactory.getLogger(EvaluationService.class);
  private final ReviewPipeline pipeline;
  private final EvaluationRepository repo;
  private final AppProperties props;
  private final AiAnalysisService ai;
  private final ObjectMapper mapper = new ObjectMapper();
  private final AtomicBoolean running = new AtomicBoolean();
  private final AtomicReference<String> progress = new AtomicReference<>("idle");

  public EvaluationService(ReviewPipeline pipeline, EvaluationRepository repo, AppProperties props, AiAnalysisService ai) { this.pipeline = pipeline; this.repo = repo; this.props = props; this.ai = ai; }

  public Map<String, Object> status() { return Map.of("running", running.get(), "progress", progress.get()); }

  public void start(String name, int repeats, List<ReviewMode> modes, boolean aiConsent) {
    if (!props.evaluation().enabled()) throw new ApiException(HttpStatus.FORBIDDEN, "EVALUATION_DISABLED", "Evaluation is disabled (app.evaluation.enabled=false).");
    boolean needsAi = modes.stream().anyMatch(m -> m != ReviewMode.STATIC_ONLY);
    if (needsAi && !aiConsent) throw new ApiException(HttpStatus.BAD_REQUEST, "AI_CONSENT_REQUIRED", "AI evaluation sends the dataset sources to the external AI provider; set externalAiConsent=true.");
    if (needsAi && !ai.available()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_NOT_CONFIGURED", "No AI provider is configured.");
    if (!running.compareAndSet(false, true)) throw new ApiException(HttpStatus.CONFLICT, "EVALUATION_RUNNING", "An experiment is already running.");
    Thread t = new Thread(() -> { try { run(name, Math.max(1, Math.min(repeats, 10)), modes); } catch (Exception e) { log.error("Evaluation failed: {}", e.toString()); progress.set("failed: " + e.getClass().getSimpleName()); } finally { running.set(false); } }, "evaluation-runner");
    t.setDaemon(true);
    t.start();
  }

  void run(String name, int repeats, List<ReviewMode> modes) throws IOException {
    Path root = Path.of(props.evaluation().datasetPath());
    String version = Files.readString(root.resolve("dataset-version.txt")).trim();
    List<Path> gts;
    try (Stream<Path> s = Files.list(root.resolve("ground-truth"))) { gts = s.filter(p -> p.toString().endsWith(".json")).sorted().toList(); }
    if (gts.isEmpty()) throw new IOException("No ground-truth files found");
    UUID group = UUID.randomUUID();
    List<EvaluationExperiment> saved = new ArrayList<>();
    int tol = props.evaluation().toleranceLines();
    Severity min = Severity.parse(props.evaluation().minSeverity());
    for (ReviewMode mode : modes) {
      int reps = mode == ReviewMode.STATIC_ONLY ? 1 : repeats;
      int tp = 0, fp = 0, fn = 0, failed = 0, runs = 0;
      long in = 0, out = 0, durSum = 0, t0 = System.nanoTime();
      Map<String, int[]> cats = new TreeMap<>();
      List<Double> f1s = new ArrayList<>();
      for (int rep = 1; rep <= reps; rep++) {
        int rtp = 0, rfp = 0, rfn = 0;
        for (Path gt : gts) {
          JsonNode g = mapper.readTree(gt.toFile());
          String file = g.get("file").asText();
          List<Matching.Truth> truth = mapper.convertValue(g.get("issues"), new TypeReference<List<Matching.Truth>>() {});
          progress.set(mode + " repeat " + rep + "/" + reps + " : " + file);
          try {
            AnalysisOutcome o = pipeline.analyze(file, Files.readString(root.resolve("datasets").resolve(file)), mode, StageListener.NOOP);
            if (o.status() == ReviewStatus.FAILED || o.ai().attempted() && !"SUCCESS".equals(o.ai().status())) { failed++; continue; }
            List<Finding> det = o.findings().stream().filter(f -> f.severity.ordinal() <= min.ordinal()).toList();
            var c = Matching.match(det, truth, tol);
            rtp += c.tp(); rfp += c.fp(); rfn += c.fn();
            c.byCategory().forEach((k, v) -> { int[] a = cats.computeIfAbsent(k, x -> new int[3]); for (int i = 0; i < 3; i++) a[i] += v[i]; });
            durSum += o.durationMs(); runs++;
            if (o.ai().attempted()) { in += o.ai().inputTokens() == null ? 0 : o.ai().inputTokens(); out += o.ai().outputTokens() == null ? 0 : o.ai().outputTokens(); }
          } catch (Exception e) { failed++; log.warn("Evaluation of {} failed: {}", file, e.getClass().getSimpleName()); }
          if (mode != ReviewMode.STATIC_ONLY) sleep(props.evaluation().aiDelayMs());
        }
        tp += rtp; fp += rfp; fn += rfn;
        f1s.add(Matching.f1(Matching.precision(rtp, rfp), Matching.recall(rtp, rfn)));
      }
      EvaluationExperiment e = new EvaluationExperiment();
      e.runGroup = group; e.experimentName = name; e.datasetVersion = version; e.reviewMode = mode.name(); e.repeats = reps; e.truePositives = tp; e.falsePositives = fp; e.falseNegatives = fn;
      e.precision = Matching.precision(tp, fp); e.recall = Matching.recall(tp, fn); e.f1Score = Matching.f1(e.precision, e.recall);
      e.f1StdDev = reps > 1 ? std(f1s) : null; e.avgDurationMs = runs == 0 ? 0 : (double) durSum / runs; e.filesEvaluated = gts.size(); e.filesFailed = failed;
      if (mode != ReviewMode.STATIC_ONLY) { e.modelName = props.ai().model(); e.promptVersion = props.ai().promptVersion(); e.inputTokens = in; e.outputTokens = out; }
      e.perCategory = mapper.writeValueAsString(cats);
      e.configuration = mapper.writeValueAsString(Map.of("analyzers", props.staticAnalysis().enabledAnalyzers(), "temperature", props.ai().temperature(), "maxOutputTokens", props.ai().maxOutputTokens(), "toleranceLines", tol, "minSeverity", min.name(), "repeats", reps, "date", Instant.now().toString()));
      e.limitations = "Small hand-built dataset; annotation provenance is stated per file (AUTO_GENERATED vs HUMAN_REVIEWED). LLM output is non-deterministic: repeats reduce but do not remove variance. Matching is line/category based and can mis-score equivalent findings. Results do not generalise beyond this dataset.";
      e.executionDurationMs = (System.nanoTime() - t0) / 1_000_000;
      repo.save(e);
      saved.add(e);
    }
    writeReport(group, saved);
    progress.set("finished");
  }

  /** Best-effort plain JSON copy of the run (for the written report); failure to write never fails the experiment. */
  private void writeReport(UUID group, List<EvaluationExperiment> rows) {
    try {
      Path dir = Path.of(props.evaluation().datasetPath()).resolve("results");
      Files.createDirectories(dir);
      Files.writeString(dir.resolve("run-" + group + ".json"), mapper.writerWithDefaultPrettyPrinter().writeValueAsString(rows.stream().map(r -> Map.of("mode", r.reviewMode, "tp", r.truePositives, "fp", r.falsePositives, "fn", r.falseNegatives,
          "precision", r.precision, "recall", r.recall, "f1", r.f1Score, "dataset", r.datasetVersion, "model", String.valueOf(r.modelName), "repeats", r.repeats)).toList()));
    } catch (Exception e) { log.warn("Could not write evaluation report file: {}", e.getClass().getSimpleName()); }
  }

  private static double std(List<Double> v) {
    double m = v.stream().mapToDouble(d -> d).average().orElse(0);
    return Math.sqrt(v.stream().mapToDouble(d -> (d - m) * (d - m)).sum() / (v.size() - 1));
  }

  private static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
}
