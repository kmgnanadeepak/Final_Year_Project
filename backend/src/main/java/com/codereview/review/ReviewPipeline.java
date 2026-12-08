package com.codereview.review;

import com.codereview.ai.AiAnalysisService;
import com.codereview.ai.prompt.SecretRedactor;
import com.codereview.ai.provider.AiProviderException;
import com.codereview.ai.response.AiResponseException;
import com.codereview.ai.response.ValidatedAiResponse;
import com.codereview.common.*;
import com.codereview.context.ContextBundle;
import com.codereview.context.ContextExtractor;
import com.codereview.parser.JavaParserService;
import com.codereview.parser.ParseDiagnostic;
import com.codereview.parser.ParseOutcome;
import com.codereview.staticanalysis.StaticAnalysisOrchestrator;
import com.codereview.staticanalysis.StaticAnalysisResult;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;

/** Executes STATIC_ONLY / AI_ONLY / HYBRID analysis. Contains the stage logic only; state tracking lives in ReviewJobService (in memory). */
@Service
public class ReviewPipeline {
  public static final String S_VALIDATE = "Validating source code", S_PARSE = "Parsing Java code", S_STATIC = "Running static analysis", S_CONTEXT = "Extracting code context",
      S_AI = "Running AI analysis", S_VALIDATE_AI = "Validating findings", S_REPORT = "Generating review report";

  private final JavaParserService parser;
  private final StaticAnalysisOrchestrator staticAnalysis;
  private final ContextExtractor contextExtractor;
  private final SecretRedactor redactor;
  private final AiAnalysisService ai;

  public ReviewPipeline(JavaParserService parser, StaticAnalysisOrchestrator staticAnalysis, ContextExtractor contextExtractor, SecretRedactor redactor, AiAnalysisService ai) {
    this.parser = parser; this.staticAnalysis = staticAnalysis; this.contextExtractor = contextExtractor; this.redactor = redactor; this.ai = ai;
  }

  public AnalysisOutcome analyze(String fileName, String source, ReviewMode mode, StageListener listener) {
    long t0 = System.nanoTime();
    String[] lines = source.split("\r?\n", -1);
    List<String> limitations = new ArrayList<>(List.of("Single-file analysis only: no dependency resolution, compilation or execution is performed.", "Successful parsing does not guarantee that the code compiles or behaves correctly."));
    List<String> problems = new ArrayList<>();
    stage(listener, S_VALIDATE, () -> null);

    ParseOutcome parse = stage(listener, S_PARSE, () -> parser.parse(source));
    List<Finding> findings = new ArrayList<>();
    List<com.codereview.staticanalysis.AnalyzerExecution> execs = new ArrayList<>();
    if (!parse.success()) {
      for (ParseDiagnostic d : parse.diagnostics()) findings.add(syntaxFinding(d, fileName, lines));
      limitations.add("The file did not parse: static analyzers that need a valid syntax tree were skipped and context extraction is limited.");
      problems.add("Syntax errors prevented complete static analysis.");
    }

    boolean staticRan = false;
    if (mode != ReviewMode.AI_ONLY && parse.success()) {
      StaticAnalysisResult sr = stage(listener, S_STATIC, () -> staticAnalysis.run(fileName, source));
      staticRan = true;
      findings.addAll(sr.findings());
      execs.addAll(sr.executions());
      if (sr.anyFailed()) problems.add("One or more static analyzers failed or timed out.");
      if (sr.allFailed()) limitations.add("All static analyzers failed; no rule-based findings are available.");
    }
    int n = 1;
    for (Finding f : findings) if (f.id == null) f.id = String.format("S-%03d", n++);

    AnalysisOutcome.AiRun aiRun = AnalysisOutcome.AiRun.notRun();
    ValidatedAiResponse validated = null;
    boolean aiFailed = false;
    if (mode != ReviewMode.STATIC_ONLY) {
      SecretRedactor.Redaction red = redactor.redact(source);
      ContextBundle ctx = stage(listener, S_CONTEXT, () -> contextExtractor.build(red.text(), parse, findings.stream().filter(f -> f.source != FindingSource.JAVAPARSER || f.category != Category.SYNTAX).toList()));
      if (ctx.hasOmissions()) limitations.add("Part of the file was not sent to the AI because of size limits: " + String.join("; ", ctx.omitted()));
      if (red.count() > 0) limitations.add(red.count() + " credential-like value(s) were redacted before being sent to the AI (lines " + red.lines() + ").");
      List<Finding> sendable = findings.stream().filter(f -> f.category != Category.SYNTAX).toList();
      long a0 = System.nanoTime();
      try {
        var raw = stage(listener, S_AI, () -> ai.call(fileName, lines.length, mode, sendable, ctx, red.count(), parse.success()));
        validated = stage(listener, S_VALIDATE_AI, () -> ai.validate(raw.result().text(), lines, sendable));
        aiRun = new AnalysisOutcome.AiRun(true, "SUCCESS", raw.result().provider(), raw.result().model(), raw.promptVersion(), raw.inputTokens(), raw.outputTokens(), (System.nanoTime() - a0) / 1_000_000, null, red.count(), validated.warnings());
        limitations.addAll(validated.limitations());
        limitations.add("AI findings are potential issues generated by a language model; they require human review.");
      } catch (AiProviderException | AiResponseException e) {
        aiFailed = true;
        String msg = e.getMessage();
        aiRun = new AnalysisOutcome.AiRun(true, e instanceof AiProviderException pe ? "FAILED_" + pe.kind() : "FAILED_INVALID_RESPONSE", ai.providerName(), ai.modelName(), null, null, null, (System.nanoTime() - a0) / 1_000_000, msg, red.count(), List.of());
        problems.add("AI analysis failed: " + msg);
        limitations.add("AI analysis did not complete, so this report contains " + (staticRan ? "static analysis findings only." : "no AI findings."));
      }
    }

    String model = aiRun.model();
    final ValidatedAiResponse validatedFinal = validated;
    List<Finding> finals = stage(listener, S_REPORT, () -> FindingMerger.merge(findings, validatedFinal, model, lines));
    ReviewStatus status = decide(mode, parse.success(), execs, aiFailed, finals, staticRan);
    String summary = validated != null && validated.summary() != null ? validated.summary() : fallbackSummary(finals, mode);
    List<String> recs = validated == null ? List.of() : validated.recommendations();
    return new AnalysisOutcome(status, problems.isEmpty() ? null : String.join(" ", problems), finals, summary, recs, limitations, execs, aiRun, parse, (System.nanoTime() - t0) / 1_000_000);
  }

  public AnalysisOutcome analyzeIndexedStatic(String fileName, String source, ParseOutcome parse) {
    long t0 = System.nanoTime();
    String[] lines = source.split("\r?\n", -1);
    List<String> limitations = new ArrayList<>();
    List<String> problems = new ArrayList<>();
    List<Finding> findings = new ArrayList<>();
    List<com.codereview.staticanalysis.AnalyzerExecution> execs = new ArrayList<>();

    if (!parse.success()) {
      for (ParseDiagnostic d : parse.diagnostics()) findings.add(syntaxFinding(d, fileName, lines));
      limitations.add("The file did not parse: static analyzers that need a valid syntax tree were skipped.");
      problems.add("Syntax errors prevented complete static analysis.");
    } else {
      StaticAnalysisResult sr = staticAnalysis.run(fileName, source);
      findings.addAll(sr.findings());
      execs.addAll(sr.executions());
      if (sr.anyFailed()) problems.add("One or more static analyzers failed or timed out.");
    }

    int n = 1;
    for (Finding f : findings) if (f.id == null) f.id = String.format("S-%03d", n++);

    AnalysisOutcome.AiRun aiRun = AnalysisOutcome.AiRun.notRun();
    ReviewStatus status = findings.isEmpty() ? ReviewStatus.COMPLETED : ReviewStatus.COMPLETED;
    String summary = fallbackSummary(findings, ReviewMode.STATIC_ONLY);

    return new AnalysisOutcome(status, problems.isEmpty() ? null : String.join(" ", problems), findings, summary, List.of(), limitations, execs, aiRun, parse, (System.nanoTime() - t0) / 1_000_000);
  }

  private static ReviewStatus decide(ReviewMode mode, boolean parsed, List<com.codereview.staticanalysis.AnalyzerExecution> execs, boolean aiFailed, List<Finding> finals, boolean staticRan) {
    boolean staticOk = staticRan && execs.stream().anyMatch(e -> "SUCCESS".equals(e.status()));
    boolean staticPartial = staticRan && execs.stream().anyMatch(e -> !"SUCCESS".equals(e.status()));
    return switch (mode) {
      case AI_ONLY -> aiFailed ? ReviewStatus.FAILED : ReviewStatus.COMPLETED;
      case STATIC_ONLY -> !parsed ? (finals.isEmpty() ? ReviewStatus.FAILED : ReviewStatus.PARTIALLY_COMPLETED) : !staticOk ? ReviewStatus.FAILED : staticPartial ? ReviewStatus.PARTIALLY_COMPLETED : ReviewStatus.COMPLETED;
      case HYBRID -> {
        if (aiFailed && !staticOk) yield ReviewStatus.FAILED;
        yield aiFailed || !parsed || staticPartial || (staticRan && !staticOk) ? ReviewStatus.PARTIALLY_COMPLETED : ReviewStatus.COMPLETED;
      }
    };
  }

  private static Finding syntaxFinding(ParseDiagnostic d, String fileName, String[] lines) {
    Finding f = new Finding();
    f.title = "Syntax error"; f.analyzer = "JavaParser"; f.ruleId = "SYNTAX_PARSE_ERROR"; f.source = FindingSource.JAVAPARSER; f.category = Category.SYNTAX; f.severity = Severity.CRITICAL;
    f.fileName = fileName; f.startLine = Math.max(1, d.line()); f.endLine = f.startLine; f.startColumn = d.column(); f.endColumn = d.column();
    f.description = d.message(); f.recommendation = d.detail(); f.evidence = "JavaParser reported a parse problem at line " + d.line() + ", column " + d.column() + ".";
    f.provenance.add("JavaParser:SYNTAX_PARSE_ERROR");
    return f;
  }

  static String fallbackSummary(List<Finding> fs, ReviewMode mode) {
    if (fs.isEmpty()) return "No issues were detected by the selected analysis methods. This does not guarantee that the code is free of bugs.";
    Map<Severity, Integer> c = new EnumMap<>(Severity.class);
    fs.forEach(f -> c.merge(f.severity, 1, Integer::sum));
    StringBuilder sb = new StringBuilder(fs.size() + " issue(s) detected (" + mode + "): ");
    c.forEach((k, v) -> sb.append(v).append(' ').append(k).append(", "));
    return sb.substring(0, sb.length() - 2) + ". Review each finding before changing code.";
  }

  private <T> T stage(StageListener l, String name, Supplier<T> body) {
    l.started(name);
    long t = System.nanoTime();
    try { return body.get(); }
    finally { l.finished(name, (System.nanoTime() - t) / 1_000_000); }
  }
}
