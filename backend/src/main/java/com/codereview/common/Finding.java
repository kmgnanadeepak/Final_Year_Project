package com.codereview.common;

import java.util.ArrayList;
import java.util.List;

/** Internal unified issue model shared by all analyzers and the AI layer (never exposed directly by REST). */
public class Finding {
  public String id, title, analyzer, ruleId, fileName, originalCode, description, rootCause, potentialImpact, suggestedCode, recommendation, evidence;
  public Category category;
  public Severity severity;
  public FindingSource source;
  public EvidenceStrength evidenceStrength = EvidenceStrength.STRONG;
  public ValidationStatus validationStatus = ValidationStatus.RULE_BASED;
  public int startLine, endLine, startColumn, endColumn;
  public List<String> assumptions = new ArrayList<>();
  public List<String> provenance = new ArrayList<>();

  public boolean overlaps(Finding o, int gap) { return startLine <= o.endLine + gap && o.startLine <= endLine + gap; }
}
