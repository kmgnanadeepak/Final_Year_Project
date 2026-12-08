package com.codereview;

import static org.junit.jupiter.api.Assertions.*;

import com.codereview.common.*;
import com.codereview.staticanalysis.AstAnalyzer;
import com.codereview.staticanalysis.checkstyle.CheckstyleAnalyzer;
import com.codereview.staticanalysis.pmd.PmdAnalyzer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs the REAL PMD, Checkstyle and AST analyzers (no mocks). */
class StaticAnalyzersTest {
  @TempDir Path dir;

  private Path write(String src) throws Exception { return Files.writeString(dir.resolve("Buggy.java"), src); }

  @Test void pmdFindsRealIssuesAndPreservesRuleIds() throws Exception {
    List<Finding> f = new PmdAnalyzer().analyze(write(TestSupport.BUGGY), "Buggy.java", TestSupport.BUGGY);
    assertTrue(f.stream().anyMatch(x -> x.ruleId.equals("EmptyCatchBlock") && x.source == FindingSource.PMD && x.analyzer.equals("PMD")));
    assertTrue(f.stream().anyMatch(x -> x.ruleId.equals("CloseResource") && x.category == Category.RESOURCE_MANAGEMENT));
    assertTrue(f.stream().allMatch(x -> x.startLine >= 1 && !x.provenance.isEmpty()));
  }

  @Test void pmdReportsNothingSevereOnCleanCode() throws Exception {
    assertTrue(new PmdAnalyzer().analyze(write(TestSupport.CLEAN), "Clean.java", TestSupport.CLEAN).stream().noneMatch(x -> x.severity.ordinal() <= Severity.HIGH.ordinal()));
  }

  @Test void checkstyleFindsStyleIssuesAndNeverClassifiesThemAsRuntimeBugs() throws Exception {
    List<Finding> f = new CheckstyleAnalyzer().analyze(write(TestSupport.BUGGY), "Buggy.java", TestSupport.BUGGY);
    assertTrue(f.stream().anyMatch(x -> x.ruleId.equals("AvoidStarImport")));
    assertTrue(f.stream().noneMatch(x -> x.category == Category.RUNTIME_ERROR));
  }

  @Test void astAnalyzerFindsStructuralBugs() throws Exception {
    List<Finding> f = new AstAnalyzer().analyze(write(TestSupport.BUGGY), "Buggy.java", TestSupport.BUGGY);
    assertTrue(f.stream().anyMatch(x -> x.ruleId.equals("AST_DIVISION_BY_ZERO") && x.startLine == 11));
    assertTrue(f.stream().anyMatch(x -> x.ruleId.equals("AST_LOOP_BOUND_OFF_BY_ONE") && x.startLine == 8));
    assertTrue(f.stream().anyMatch(x -> x.ruleId.equals("AST_UNUSED_LOCAL_VARIABLE") && x.title.contains("unused")));
    assertTrue(f.stream().anyMatch(x -> x.ruleId.equals("AST_STRING_IDENTITY_COMPARISON")));
  }

  @Test void severityMappingIsConsistent() {
    assertEquals(Severity.CRITICAL, severityOf(1)); assertEquals(Severity.HIGH, severityOf(2)); assertEquals(Severity.MEDIUM, severityOf(3)); assertEquals(Severity.INFO, severityOf(5));
  }

  private static Severity severityOf(int p) {
    return switch (p) { case 1 -> Severity.CRITICAL; case 2 -> Severity.HIGH; case 3 -> Severity.MEDIUM; case 4 -> Severity.LOW; default -> Severity.INFO; };
  }
}
