package com.codereview.review;

import com.codereview.ai.AiAnalysisService;
import com.codereview.config.AppProperties;
import com.codereview.staticanalysis.StaticAnalysisOrchestrator;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class SystemController {
  private final AppProperties props;
  private final StaticAnalysisOrchestrator orchestrator;
  private final AiAnalysisService ai;

  public SystemController(AppProperties props, StaticAnalysisOrchestrator orchestrator, AiAnalysisService ai) { this.props = props; this.orchestrator = orchestrator; this.ai = ai; }

  @GetMapping("/health")
  public Map<String, Object> health() {
    return Map.of("status", "UP", "time", Instant.now().toString());
  }

  @GetMapping("/system/capabilities")
  public Map<String, Object> capabilities() {
    var l = props.limits();
    return Map.of("version", props.version(), "languages", List.of("java"), "modes", List.of("STATIC_ONLY", "AI_ONLY", "HYBRID"),
        "analyzers", orchestrator.activeAnalyzers().stream().map(a -> Map.of("name", a.name(), "version", a.version(), "available", true)).toList(),
        "ai", Map.of("available", ai.available(), "provider", ai.providerName(), "model", ai.modelName(), "transmitsSourceExternally", true,
            "notice", "AI and hybrid analysis send the submitted source (with obvious credentials redacted on a best-effort basis) to an external AI provider."),
        "limits", Map.of("maxSourceBytes", l.maxSourceBytes(), "maxLines", l.maxLines(), "maxSourceChars", l.maxSourceChars()),
        "evaluationEnabled", props.evaluation().enabled(),
        "storageNotice", "Finished reviews and their source are saved as local report files until you delete them.");
  }
}
