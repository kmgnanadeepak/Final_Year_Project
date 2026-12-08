package com.codereview.review;

import com.codereview.common.*;
import java.util.UUID;

public class ReviewIssue {
  public UUID id = UUID.randomUUID();
  public Review review;
  public String issueKey;
  public String title;
  public Category category;
  public Severity severity;
  public EvidenceStrength evidenceStrength;
  public FindingSource source;
  public String analyzer;
  public String ruleId;
  public int startLine;
  public int endLine;
  public Integer startColumn;
  public Integer endColumn;
  public String description;
  public String rootCause;
  public String potentialImpact;
  public String originalCode;
  public String suggestedCode;
  public String recommendation;
  public String evidence;
  public String assumptions;
  public String provenance;
  public ValidationStatus validationStatus;
}
