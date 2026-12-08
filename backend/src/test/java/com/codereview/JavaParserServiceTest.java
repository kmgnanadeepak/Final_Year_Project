package com.codereview;

import static org.junit.jupiter.api.Assertions.*;

import com.codereview.parser.JavaParserService;
import org.junit.jupiter.api.Test;

class JavaParserServiceTest {
  private final JavaParserService parser = new JavaParserService(TestSupport.props());

  @Test void parsesValidJavaAndExtractsStructure() {
    var o = parser.parse(TestSupport.BUGGY);
    assertTrue(o.success());
    var s = o.structure();
    assertEquals(3, s.methods());
    assertEquals(1, s.loops());
    assertEquals(1, s.tryBlocks());
    assertEquals("Buggy", s.types().get(0).name());
    assertTrue(s.imports().stream().anyMatch(i -> i.equals("java.io.*") || i.startsWith("java.io")));
  }

  @Test void reportsSyntaxErrorsWithLineNumbers() {
    var o = parser.parse("public class A {\n  void m() {\n    int x = ;\n  }\n}\n");
    assertFalse(o.success());
    assertNull(o.unit());
    assertFalse(o.diagnostics().isEmpty());
    assertEquals(3, o.diagnostics().get(0).line());
  }

  @Test void parsesJava21Features() { assertTrue(parser.parse("record P(int x) {}\nclass A { String f(Object o) { return switch (o) { case Integer i -> \"i\"; default -> \"o\"; }; } }").success()); }
}
