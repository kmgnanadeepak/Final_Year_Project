package com.codereview.project;

import com.codereview.common.*;
import com.codereview.review.ReviewDtos.IssueDto;
import com.codereview.review.ReviewMapper;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.github.javaparser.ast.body.*;
import java.util.*;

public final class ProjectReports {
  private ProjectReports() {}
  public record Issue(String path, String className, String methodName, List<String> relatedFiles, @JsonUnwrapped IssueDto issue) {}
  public record FileReport(String path, String status, String message, boolean cached) {}
  public record Result(List<Issue> issues, List<FileReport> files, int totalFiles, int javaFiles, int analyzedFiles, int skippedFiles,
      int failedFiles, long crossFileIssues, Map<Severity,Long> severityCounts, long durationMs, Set<String> unresolved) {}
  public record Job(UUID id, String status, String stage, String currentPath, int total, int processed, Result result, String error) {}

  static Issue issue(String path, Finding f, ProjectIndex index, List<String> related) {
    var parsed = index.parsed.get(path);
    String typeName = null, methodName = null;
    if (parsed != null && parsed.structure() != null) {
      for (var type : parsed.structure().types()) {
        if (type.startLine() > f.startLine || type.endLine() < f.endLine) continue;
        typeName = type.name();
        for (var m : type.methods()) if (m.startLine() <= f.startLine && m.endLine() >= f.endLine) methodName = m.name();
      }
    }
    f.id = path + ":" + f.id;
    return new Issue(path, typeName, methodName, related, ReviewMapper.issue(f));
  }
}
