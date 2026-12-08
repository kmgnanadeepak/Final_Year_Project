package com.codereview.staticanalysis.checkstyle;

import com.codereview.common.*;
import com.codereview.staticanalysis.StaticAnalyzer;
import com.puppycrawl.tools.checkstyle.Checker;
import com.puppycrawl.tools.checkstyle.ConfigurationLoader;
import com.puppycrawl.tools.checkstyle.PropertiesExpander;
import com.puppycrawl.tools.checkstyle.api.AuditEvent;
import com.puppycrawl.tools.checkstyle.api.AuditListener;
import com.puppycrawl.tools.checkstyle.api.Configuration;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.springframework.stereotype.Component;
import org.xml.sax.InputSource;

/** Runs real Checkstyle with resources/rulesets/checkstyle-config.xml. Style findings are never classified as runtime bugs. */
@Component
public class CheckstyleAnalyzer implements StaticAnalyzer {
  private static final Map<String, Category> CATEGORY = Map.ofEntries(
      Map.entry("ConstantName", Category.STYLE), Map.entry("LocalVariableName", Category.STYLE), Map.entry("MemberName", Category.STYLE), Map.entry("MethodName", Category.STYLE),
      Map.entry("PackageName", Category.STYLE), Map.entry("ParameterName", Category.STYLE), Map.entry("StaticVariableName", Category.STYLE), Map.entry("TypeName", Category.STYLE),
      Map.entry("AvoidStarImport", Category.STYLE), Map.entry("RedundantImport", Category.STYLE), Map.entry("UnusedImports", Category.CODE_SMELL),
      Map.entry("MethodLength", Category.MAINTAINABILITY), Map.entry("ParameterNumber", Category.MAINTAINABILITY), Map.entry("FinalClass", Category.BEST_PRACTICE),
      Map.entry("HideUtilityClassConstructor", Category.BEST_PRACTICE), Map.entry("EqualsHashCode", Category.LOGICAL_BUG), Map.entry("MissingSwitchDefault", Category.BEST_PRACTICE),
      Map.entry("SimplifyBooleanExpression", Category.CODE_SMELL), Map.entry("SimplifyBooleanReturn", Category.CODE_SMELL), Map.entry("InnerAssignment", Category.CODE_SMELL),
      Map.entry("MissingJavadocMethod", Category.MAINTAINABILITY), Map.entry("EmptyStatement", Category.CODE_SMELL), Map.entry("MultipleVariableDeclarations", Category.STYLE));

  @Override public String name() { return "Checkstyle"; }
  @Override public String version() { return Checker.class.getPackage().getImplementationVersion() == null ? "10.x" : Checker.class.getPackage().getImplementationVersion(); }

  @Override
  public List<Finding> analyze(Path file, String fileName, String source) throws Exception {
    List<Finding> out = new ArrayList<>();
    Checker checker = new Checker();
    try (InputStream in = getClass().getClassLoader().getResourceAsStream("rulesets/checkstyle-config.xml")) {
      if (in == null) throw new IllegalStateException("checkstyle-config.xml not found on classpath");
      Configuration cfg = ConfigurationLoader.loadConfiguration(new InputSource(in), new PropertiesExpander(new Properties()), ConfigurationLoader.IgnoredModulesOptions.EXECUTE);
      checker.setModuleClassLoader(Checker.class.getClassLoader());
      checker.setLocaleLanguage("en");
      checker.setLocaleCountry("US");
      checker.configure(cfg);
      checker.addListener(new Collector(out, fileName));
      checker.process(List.of(file.toFile()));
    } finally {
      checker.destroy();
    }
    return out;
  }

  private static final class Collector implements AuditListener {
    private final List<Finding> out;
    private final String fileName;
    Collector(List<Finding> out, String fileName) { this.out = out; this.fileName = fileName; }

    @Override public void auditStarted(AuditEvent e) { /* not needed */ }
    @Override public void auditFinished(AuditEvent e) { /* not needed */ }
    @Override public void fileStarted(AuditEvent e) { /* not needed */ }
    @Override public void fileFinished(AuditEvent e) { /* not needed */ }
    @Override public void addException(AuditEvent e, Throwable t) { throw new IllegalStateException("Checkstyle failed: " + t.getClass().getSimpleName()); }

    @Override
    public void addError(AuditEvent e) {
      String src = e.getSourceName() == null ? "Unknown" : e.getSourceName();
      String rule = src.substring(src.lastIndexOf('.') + 1).replaceAll("Check$", "");
      Finding f = new Finding();
      f.analyzer = "Checkstyle";
      f.source = FindingSource.CHECKSTYLE;
      f.ruleId = rule;
      f.title = rule.replaceAll("([a-z0-9])([A-Z])", "$1 $2");
      f.fileName = fileName;
      f.startLine = Math.max(e.getLine(), 1);
      f.endLine = f.startLine;
      f.startColumn = e.getColumn();
      f.endColumn = e.getColumn();
      f.description = e.getMessage();
      f.category = CATEGORY.getOrDefault(rule, Category.STYLE);
      f.severity = switch (e.getSeverityLevel()) { case ERROR -> Severity.MEDIUM; case WARNING -> Severity.LOW; default -> Severity.INFO; };
      f.evidence = "Checkstyle module " + rule + " reported: " + e.getMessage();
      f.provenance.add("Checkstyle:" + rule);
      out.add(f);
    }
  }
}
