package com.codereview;

import static org.junit.jupiter.api.Assertions.*;

import com.codereview.exception.ApiException;
import com.codereview.validation.SourceValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SourceValidatorTest {
  private final SourceValidator v = new SourceValidator(TestSupport.props());

  @Test void acceptsValidJava() { var r = v.validate("Main.java", "java", "class A {}"); assertEquals("Main.java", r.fileName()); assertEquals(1, r.totalLines()); }
  @Test void defaultsMissingFileName() { assertEquals("Main.java", v.validate(null, null, "class A {}").fileName()); }
  @Test void rejectsEmptySource() { assertEquals("INVALID_INPUT", assertThrows(ApiException.class, () -> v.validate("A.java", "java", "  ")).code()); }
  @Test void rejectsUnsupportedLanguage() { assertEquals("UNSUPPORTED_LANGUAGE", assertThrows(ApiException.class, () -> v.validate("a.py", "python", "x")).code()); }
  @Test void rejectsWrongExtension() { assertEquals("UNSUPPORTED_FILE_TYPE", assertThrows(ApiException.class, () -> v.validate("A.txt", "java", "x")).code()); }

  @ParameterizedTest @ValueSource(strings = {"../Evil.java", "..\\Evil.java", "/etc/passwd.java", "a/b.java", "A\u0000.java", "con<>.java"})
  void rejectsPathTraversalAndInvalidNames(String name) { assertThrows(ApiException.class, () -> v.validate(name, "java", "class A {}")); }

  @Test void rejectsOversizedSource() { assertEquals("SOURCE_TOO_LARGE", assertThrows(ApiException.class, () -> v.validate("A.java", "java", "a".repeat(300_000))).code()); }
  @Test void rejectsNulCharacters() { assertEquals("INVALID_ENCODING", assertThrows(ApiException.class, () -> v.validate("A.java", "java", "class A {\u0000}")).code()); }
  @Test void rejectsDeepNesting() { assertEquals("EXCESSIVE_COMPLEXITY", assertThrows(ApiException.class, () -> v.validate("A.java", "java", "{".repeat(200))).code()); }
  @Test void ignoresBracesInStringsAndComments() { assertDoesNotThrow(() -> v.validate("A.java", "java", "class A { String s = \"{{{{{{\"; // {{{{{{{\n }")); }
}
