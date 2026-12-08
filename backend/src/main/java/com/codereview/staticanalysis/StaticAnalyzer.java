package com.codereview.staticanalysis;

import com.codereview.common.Finding;
import java.nio.file.Path;
import java.util.List;

/** Contract for independent static analyzers. Implementations must never execute the submitted code. */
public interface StaticAnalyzer {
  String name();
  String version();
  /** @param file temp copy of the source inside an isolated directory; @param source the same content for in-memory analyzers */
  List<Finding> analyze(Path file, String fileName, String source) throws Exception;
}
