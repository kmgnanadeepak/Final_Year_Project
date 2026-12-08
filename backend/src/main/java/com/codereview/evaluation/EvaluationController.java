package com.codereview.evaluation;

import com.codereview.common.ReviewMode;
import com.codereview.exception.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/evaluation")
public class EvaluationController {
  public record RunRequest(String name, Integer repeats, List<ReviewMode> modes) {}
  public record RubricRequest(Double explanationQuality, Double correctionCorrectness, String notes) {}
  private final EvaluationRepository repo;
  private final EvaluationService service;
  private final ObjectMapper mapper = new ObjectMapper();

  public EvaluationController(EvaluationRepository repo, EvaluationService service) { this.repo = repo; this.service = service; }

  @GetMapping("/experiments") public List<Map<String, Object>> list() { return repo.findAllByOrderByCreatedAtDesc().stream().map(this::dto).toList(); }

  @GetMapping("/experiments/{id}")
  public Map<String, Object> get(@PathVariable UUID id) { return dto(repo.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EXPERIMENT_NOT_FOUND", "Experiment not found."))); }

  @GetMapping("/status") public Map<String, Object> status() { return service.status(); }

  /** Controlled local mechanism: disabled with app.evaluation.enabled=false. Runs in the background; poll /status. */
  @PostMapping("/experiments")
  public ResponseEntity<Map<String, String>> run(@RequestBody RunRequest r) {
    List<ReviewMode> modes = r.modes() == null || r.modes().isEmpty() ? List.of(ReviewMode.STATIC_ONLY, ReviewMode.AI_ONLY, ReviewMode.HYBRID) : r.modes();
    service.start(r.name() == null || r.name().isBlank() ? "experiment-" + java.time.LocalDate.now() : r.name().trim(), r.repeats() == null ? 1 : r.repeats(), modes, true);
    return ResponseEntity.accepted().body(Map.of("status", "STARTED"));
  }

  /** Manual, human-entered rubric scores (explanation quality 1-5, correction correctness 0-1). Never auto-generated. */
  @PatchMapping("/experiments/{id}/rubric")
  public Map<String, Object> rubric(@PathVariable UUID id, @RequestBody RubricRequest r) {
    EvaluationExperiment e = repo.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EXPERIMENT_NOT_FOUND", "Experiment not found."));
    if (r.explanationQuality() != null && (r.explanationQuality() < 1 || r.explanationQuality() > 5) || r.correctionCorrectness() != null && (r.correctionCorrectness() < 0 || r.correctionCorrectness() > 1))
      throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_RUBRIC", "explanationQuality must be 1-5 and correctionCorrectness 0-1.");
    e.explanationQuality = r.explanationQuality(); e.correctionCorrectness = r.correctionCorrectness(); e.rubricNotes = r.notes() == null ? null : r.notes().substring(0, Math.min(2000, r.notes().length()));
    return dto(repo.save(e));
  }

  private Map<String, Object> dto(EvaluationExperiment e) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("id", e.id); m.put("runGroup", e.runGroup); m.put("experimentName", e.experimentName); m.put("datasetVersion", e.datasetVersion); m.put("reviewMode", e.reviewMode); m.put("modelName", e.modelName);
    m.put("promptVersion", e.promptVersion); m.put("repeats", e.repeats); m.put("truePositives", e.truePositives); m.put("falsePositives", e.falsePositives); m.put("falseNegatives", e.falseNegatives);
    m.put("precision", e.precision); m.put("recall", e.recall); m.put("f1Score", e.f1Score); m.put("f1StdDev", e.f1StdDev); m.put("avgDurationMs", e.avgDurationMs); m.put("inputTokens", e.inputTokens);
    m.put("outputTokens", e.outputTokens); m.put("filesEvaluated", e.filesEvaluated); m.put("filesFailed", e.filesFailed); m.put("explanationQuality", e.explanationQuality);
    m.put("correctionCorrectness", e.correctionCorrectness); m.put("rubricNotes", e.rubricNotes); m.put("limitations", e.limitations); m.put("executionDurationMs", e.executionDurationMs); m.put("createdAt", e.createdAt);
    try { m.put("perCategory", mapper.readValue(e.perCategory, Map.class)); m.put("configuration", mapper.readValue(e.configuration, Map.class)); } catch (Exception ex) { m.put("perCategory", Map.of()); m.put("configuration", Map.of()); }
    return m;
  }
}
