package com.codereview.ai;

import com.codereview.ai.prompt.PromptBuilder;
import com.codereview.ai.provider.AiProvider;
import com.codereview.ai.provider.AiProviderException;
import com.codereview.ai.provider.AiResult;
import com.codereview.ai.response.AiResponseValidator;
import com.codereview.ai.response.ValidatedAiResponse;
import com.codereview.common.Finding;
import com.codereview.common.ReviewMode;
import com.codereview.config.AppProperties;
import com.codereview.context.ContextBundle;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Calls the configured LLM with limited retries and validates the answer. Source code is never logged. */
@Service
public class AiAnalysisService {
  private static final Logger log = LoggerFactory.getLogger(AiAnalysisService.class);

  /** Raw call result: tokens are summed over attempts. */
  public record RawCall(AiResult result, String promptVersion, int attempts, int inputTokens, int outputTokens) {}

  private final AiProvider provider;
  private final PromptBuilder prompts;
  private final AiResponseValidator validator;
  private final AppProperties.Ai cfg;

  public AiAnalysisService(AiProvider provider, PromptBuilder prompts, AiResponseValidator validator, AppProperties props) {
    this.provider = provider; this.prompts = prompts; this.validator = validator; this.cfg = props.ai();
  }

  public boolean available() { return provider.isAvailable(); }
  public String providerName() { return provider.providerName(); }
  public String modelName() { return provider.modelName(); }

  public RawCall call(String fileName, int totalLines, ReviewMode mode, List<Finding> staticFindings, ContextBundle ctx, int redactions, boolean syntaxValid) {
    PromptBuilder.Prompt p = prompts.build(fileName, totalLines, mode, staticFindings, ctx, redactions, syntaxValid);
    var call = com.codereview.ai.provider.Completion.call(provider, cfg, p.system(), p.user());
    var r = call.result();
    return new RawCall(r, p.version(), call.attempts(), r.inputTokens() == null ? 0 : r.inputTokens(), r.outputTokens() == null ? 0 : r.outputTokens());
  }

  public ValidatedAiResponse validate(String raw, String[] sourceLines, List<Finding> staticFindings) {
    return validator.validate(raw, sourceLines, staticFindings.stream().map(f -> f.id).collect(Collectors.toSet()));
  }
}
