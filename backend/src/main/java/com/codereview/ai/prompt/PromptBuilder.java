package com.codereview.ai.prompt;

import com.codereview.common.Finding;
import com.codereview.common.ReviewMode;
import com.codereview.config.AppProperties;
import com.codereview.context.ContextBundle;
import com.codereview.context.IssueContext;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Builds versioned prompts: trusted instructions live in the system prompt; untrusted code and analyzer text are fenced with a random nonce. */
@Component
public class PromptBuilder {
  public record Prompt(String system, String user, String version) {}

  private final String version;
  private final String systemTemplate;
  private final String userTemplate;

  public PromptBuilder(AppProperties props) {
    this.version = props.ai().promptVersion();
    this.systemTemplate = load("prompts/review-system-" + version + ".txt");
    this.userTemplate = load("prompts/review-user-" + version + ".txt");
  }

  public Prompt build(String fileName, int totalLines, ReviewMode mode, List<Finding> staticFindings, ContextBundle ctx, int redactions, boolean syntaxValid) {
    String nonce = UUID.randomUUID().toString().substring(0, 8);
    StringBuilder notes = new StringBuilder();
    notes.append(ctx.fullSource() ? "The complete source file is shown. " : "Only AST-selected parts of the file are shown; omitted: " + String.join("; ", ctx.omitted()) + ". Do not assume omitted code is correct. ");
    if (!syntaxValid) notes.append("The file did NOT parse as valid Java syntax; review what you can and say so in limitations. ");
    if (redactions > 0) notes.append(redactions).append(" credential-like value(s) were replaced with [REDACTED]. ");
    String user = fill(userTemplate, Map.of("LANGUAGE", "Java", "MODE", mode.name(), "FILE_NAME", sanitize(fileName), "TOTAL_LINES", String.valueOf(totalLines), "PREFERENCES",
        "Be precise and concise; prefer correctness over quantity.", "CODE_NOTES", notes.toString(), "STRUCTURE", ctx.structure(), "NONCE", nonce, "CODE", ctx.numberedCode(), "STATIC_FINDINGS", renderFindings(staticFindings, ctx, mode)));
    return new Prompt(systemTemplate, user, version);
  }

  private String renderFindings(List<Finding> fs, ContextBundle ctx, ReviewMode mode) {
    if (mode == ReviewMode.AI_ONLY) return "Static analysis was not run in this mode. Report potential issues in additionalFindings only.";
    if (fs.isEmpty()) return "Static analysis reported no findings. You must still review the code for issues static tools cannot see.";
    StringBuilder sb = new StringBuilder();
    for (Finding f : fs) {
      IssueContext c = ctx.issues().stream().filter(i -> f.id.equals(i.issueId())).findFirst().orElse(null);
      sb.append(String.format("[%s] %s/%s %s lines %d-%d (%s: %s) %s%n", f.id, f.severity, f.category, f.analyzer, f.startLine, f.endLine, f.analyzer, f.ruleId, f.description));
      if (c != null) {
        if (c.containingMethod() != null) sb.append("  in ").append(c.containingClass()).append('.').append(c.containingMethod()).append(c.parameters().isEmpty() ? "()" : "(" + String.join(", ", c.parameters()) + ")").append(c.returnType() == null ? "" : " returns " + c.returnType()).append('\n');
        if (!c.variables().isEmpty()) sb.append("  variables: ").append(String.join("; ", c.variables())).append('\n');
        if (!c.exceptionContext().isEmpty()) sb.append("  exception handling: ").append(String.join("; ", c.exceptionContext())).append('\n');
        if (!c.methodCalls().isEmpty()) sb.append("  calls: ").append(String.join(", ", c.methodCalls())).append('\n');
        if (c.ruleDescription() != null) sb.append("  rule: ").append(c.ruleDescription()).append('\n');
        if (!ctx.fullSource()) sb.append("  snippet:\n").append(c.snippet().indent(4));
      }
    }
    return sb.toString();
  }

  private static String sanitize(String name) { return name == null ? "Main.java" : name.replaceAll("[^A-Za-z0-9_.$-]", "_"); }

  private static String fill(String t, Map<String, String> v) {
    String out = t;
    for (var e : v.entrySet()) out = out.replace("{{" + e.getKey() + "}}", e.getValue());
    return out;
  }

  private static String load(String path) {
    try (var in = new ClassPathResource(path).getInputStream()) { return new String(in.readAllBytes(), StandardCharsets.UTF_8); }
    catch (IOException e) { throw new UncheckedIOException("Missing prompt template " + path, e); }
  }
}
