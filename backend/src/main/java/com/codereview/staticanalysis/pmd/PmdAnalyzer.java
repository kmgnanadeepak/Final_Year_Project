package com.codereview.staticanalysis.pmd;

import com.codereview.common.*;
import com.codereview.staticanalysis.StaticAnalyzer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.sourceforge.pmd.PMDConfiguration;
import net.sourceforge.pmd.PMDVersion;
import net.sourceforge.pmd.PmdAnalysis;
import net.sourceforge.pmd.reporting.Report;
import net.sourceforge.pmd.reporting.RuleViolation;
import org.springframework.stereotype.Component;

/** Runs real PMD 7 using the curated ruleset in resources/rulesets/pmd-ruleset.xml. */
@Component
public class PmdAnalyzer implements StaticAnalyzer {
  static final String RULESET = "rulesets/pmd-ruleset.xml";
  private static final Map<String, Category> RULE_OVERRIDES = Map.ofEntries(
      Map.entry("CloseResource", Category.RESOURCE_MANAGEMENT), Map.entry("UnusedLocalVariable", Category.CODE_SMELL), Map.entry("UnusedPrivateField", Category.CODE_SMELL),
      Map.entry("UnusedPrivateMethod", Category.CODE_SMELL), Map.entry("UnusedFormalParameter", Category.CODE_SMELL), Map.entry("UnusedAssignment", Category.CODE_SMELL),
      Map.entry("EmptyCatchBlock", Category.BEST_PRACTICE), Map.entry("NullAssignment", Category.LOGICAL_BUG), Map.entry("ReturnEmptyCollectionRatherThanNull", Category.BEST_PRACTICE),
      Map.entry("CompareObjectsWithEquals", Category.LOGICAL_BUG), Map.entry("UseEqualsToCompareStrings", Category.LOGICAL_BUG), Map.entry("CyclomaticComplexity", Category.MAINTAINABILITY),
      Map.entry("CognitiveComplexity", Category.MAINTAINABILITY), Map.entry("NPathComplexity", Category.MAINTAINABILITY), Map.entry("AvoidCatchingNPE", Category.BEST_PRACTICE),
      Map.entry("AvoidUsingHardCodedIP", Category.SECURITY), Map.entry("AssignmentInOperand", Category.CODE_SMELL));

  @Override public String name() { return "PMD"; }
  @Override public String version() { return PMDVersion.VERSION; }

  @Override
  public List<Finding> analyze(Path file, String fileName, String source) {
    PMDConfiguration cfg = new PMDConfiguration();
    cfg.addInputPath(file);
    cfg.addRuleSet(RULESET);
    cfg.setIgnoreIncrementalAnalysis(true);
    cfg.setThreads(1);
    List<Finding> out = new ArrayList<>();
    try (PmdAnalysis analysis = PmdAnalysis.create(cfg)) {
      Report report = analysis.performAnalysisAndCollectReport();
      if (!report.getConfigurationErrors().isEmpty())
        throw new IllegalStateException("PMD ruleset configuration error: " + report.getConfigurationErrors().get(0).issue());
      if (!report.getProcessingErrors().isEmpty() && report.getViolations().isEmpty())
        throw new IllegalStateException("PMD could not process the file: " + report.getProcessingErrors().get(0).getMsg());
      for (RuleViolation v : report.getViolations()) out.add(toFinding(v, fileName));
    }
    return out;
  }

  static Finding toFinding(RuleViolation v, String fileName) {
    var rule = v.getRule();
    Finding f = new Finding();
    f.analyzer = "PMD";
    f.source = FindingSource.PMD;
    f.ruleId = rule.getName();
    f.title = humanize(rule.getName());
    f.fileName = fileName;
    f.startLine = v.getBeginLine();
    f.endLine = Math.max(v.getEndLine(), v.getBeginLine());
    f.startColumn = v.getBeginColumn();
    f.endColumn = v.getEndColumn();
    f.description = v.getDescription();
    f.category = category(rule.getName(), rule.getRuleSetName());
    f.severity = severity(rule.getPriority().getPriority());
    f.evidence = "PMD rule " + rule.getName() + " (" + rule.getRuleSetName() + "): " + (rule.getDescription() == null ? "" : rule.getDescription().strip().replaceAll("\\s+", " "));
    f.provenance.add("PMD:" + rule.getName());
    return f;
  }

  static Category category(String rule, String ruleSet) {
    Category c = RULE_OVERRIDES.get(rule);
    if (c != null) return c;
    String rs = ruleSet == null ? "" : ruleSet.toLowerCase().replace(" ", "");
    return switch (rs) {
      case "errorprone" -> Category.LOGICAL_BUG;
      case "bestpractices" -> Category.BEST_PRACTICE;
      case "performance" -> Category.PERFORMANCE;
      case "security" -> Category.SECURITY;
      case "design" -> Category.MAINTAINABILITY;
      case "multithreading" -> Category.RUNTIME_ERROR;
      case "codestyle", "documentation" -> Category.STYLE;
      default -> Category.CODE_SMELL;
    };
  }

  /** PMD priority 1..5 -> CRITICAL..INFO. */
  static Severity severity(int p) {
    return switch (p) { case 1 -> Severity.CRITICAL; case 2 -> Severity.HIGH; case 3 -> Severity.MEDIUM; case 4 -> Severity.LOW; default -> Severity.INFO; };
  }

  static String humanize(String ruleName) { return ruleName.replaceAll("([a-z0-9])([A-Z])", "$1 $2"); }
}
