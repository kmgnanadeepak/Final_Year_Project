package com.codereview;

import static org.junit.jupiter.api.Assertions.*;

import com.codereview.common.Finding;
import com.codereview.staticanalysis.*;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

class OrchestratorTest {
  private static ThreadPoolTaskExecutor exec() { var e = new ThreadPoolTaskExecutor(); e.setCorePoolSize(3); e.initialize(); return e; }

  private static StaticAnalyzer fake(String name, boolean fail) {
    return new StaticAnalyzer() {
      public String name() { return name; }
      public String version() { return "1"; }
      public List<Finding> analyze(Path f, String n, String s) throws Exception {
        if (fail) throw new IllegalStateException("boom");
        Finding x = new Finding(); x.analyzer = name; x.ruleId = "R"; x.startLine = 1; x.endLine = 1; x.category = com.codereview.common.Category.STYLE; x.severity = com.codereview.common.Severity.LOW; x.description = "d"; x.title = "t";
        return List.of(x);
      }
    };
  }

  @Test void oneAnalyzerFailingDoesNotLoseOtherResults() {
    var props = new com.codereview.config.AppProperties("t", List.of(), TestSupport.props().limits(), new com.codereview.config.AppProperties.StaticAnalysis(List.of("pmd", "checkstyle"), 5, 2), TestSupport.props().review(), TestSupport.props().ai(), TestSupport.props().evaluation());
    var o = new StaticAnalysisOrchestrator(List.of(fake("PMD", false), fake("Checkstyle", true)), exec(), props);
    var r = o.run("A.java", "class A {}");
    assertEquals(1, r.findings().size());
    assertEquals("S-001", r.findings().get(0).id);
    assertTrue(r.anyFailed());
    assertFalse(r.allFailed());
    assertEquals("FAILED", r.executions().stream().filter(e -> e.analyzer().equals("Checkstyle")).findFirst().get().status());
  }

  @Test void realOrchestrationProducesIdsDurationsAndProvenance() {
    var o = new StaticAnalysisOrchestrator(List.of(new com.codereview.staticanalysis.pmd.PmdAnalyzer(), new com.codereview.staticanalysis.checkstyle.CheckstyleAnalyzer(), new AstAnalyzer()), exec(), TestSupport.props());
    var r = o.run("Buggy.java", TestSupport.BUGGY);
    assertEquals(3, r.executions().size());
    assertTrue(r.executions().stream().allMatch(e -> e.durationMs() >= 0));
    assertTrue(r.findings().stream().allMatch(f -> f.id != null && !f.provenance.isEmpty()));
  }
}
