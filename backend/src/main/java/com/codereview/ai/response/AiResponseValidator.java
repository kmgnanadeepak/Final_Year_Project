package com.codereview.ai.response;

import com.codereview.common.*;
import com.codereview.config.AppProperties;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Parses and validates LLM output. Invalid items are rejected and reported as warnings; nothing is ever fabricated to fill gaps. */
@Component
public class AiResponseValidator {
  private static final int MAX_FIELD = 4000, MAX_ADDITIONAL = 30;
  private static final Pattern VERIFICATION_CLAIM = Pattern.compile("(?i)\\b(i|we)\\s+(have\\s+)?(compiled|executed|ran|tested)\\b|\\bverified (by|through) (compiling|running|testing)\\b|\\bpasses all tests\\b");
  private final ObjectMapper mapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
  private final int maxChars;
  private final String model;

  public AiResponseValidator(AppProperties props) { this.maxChars = props.ai().maxResponseChars(); this.model = props.ai().model(); }

  public ValidatedAiResponse validate(String raw, String[] sourceLines, Set<String> staticIds) {
    if (raw == null || raw.isBlank()) throw new AiResponseException("The AI returned an empty response.");
    if (raw.length() > maxChars) throw new AiResponseException("The AI response exceeded the size limit (" + maxChars + " characters).");
    AiReviewResponse r;
    try { r = mapper.readValue(extractJson(raw), AiReviewResponse.class); }
    catch (Exception e) { throw new AiResponseException("The AI response was not valid JSON for the expected schema."); }
    List<String> warnings = new ArrayList<>();
    String summary = cap(r.summary(), "summary", warnings);
    if (summary == null || summary.isBlank()) { warnings.add("AI summary missing."); summary = null; }

    Map<String, AiReviewResponse.Enrichment> enr = new LinkedHashMap<>();
    for (var e : orEmpty(r.staticFindingEnrichments())) {
      if (e == null || e.issueId() == null || !staticIds.contains(e.issueId().trim())) { warnings.add("Rejected enrichment referencing unknown issue id '" + (e == null ? null : e.issueId()) + "'."); continue; }
      if (blank(e.explanation()) && blank(e.rootCause())) { warnings.add("Rejected empty enrichment for " + e.issueId() + "."); continue; }
      List<String> as = new ArrayList<>(orEmpty(e.assumptions()));
      if (claimsVerification(e.explanation(), e.suggestedCode(), e.recommendation())) { as.add("The model claimed to have verified the correction; this tool has NOT compiled or tested it."); warnings.add("Verification claim flagged for " + e.issueId() + "."); }
      enr.putIfAbsent(e.issueId().trim(), new AiReviewResponse.Enrichment(e.issueId().trim(), cap(e.explanation(), "explanation", warnings), cap(e.rootCause(), "rootCause", warnings), cap(e.potentialImpact(), "potentialImpact", warnings),
          cap(e.suggestedCode(), "suggestedCode", warnings), cap(e.recommendation(), "recommendation", warnings), cap(e.evidence(), "evidence", warnings), as));
    }

    List<Finding> extra = new ArrayList<>();
    int idx = 1;
    for (var a : orEmpty(r.additionalFindings())) {
      if (extra.size() >= MAX_ADDITIONAL) { warnings.add("Additional findings beyond " + MAX_ADDITIONAL + " were ignored."); break; }
      String why = reject(a, sourceLines.length);
      if (why != null) { warnings.add("Rejected additional finding '" + (a == null ? "" : a.title()) + "': " + why); continue; }
      Finding f = new Finding();
      f.id = "A-" + String.format("%03d", idx++);
      f.title = cap(a.title(), "title", warnings);
      f.category = Category.parse(a.category());
      f.severity = Severity.parse(a.severity());
      f.startLine = a.startLine();
      f.endLine = a.endLine();
      f.description = cap(a.description(), "description", warnings);
      f.rootCause = cap(a.rootCause(), "rootCause", warnings);
      f.potentialImpact = cap(a.potentialImpact(), "potentialImpact", warnings);
      f.suggestedCode = emptyToNull(cap(a.suggestedCode(), "suggestedCode", warnings));
      f.recommendation = cap(a.recommendation(), "recommendation", warnings);
      f.evidence = cap(a.evidence(), "evidence", warnings);
      f.assumptions = new ArrayList<>(orEmpty(a.assumptions()));
      if (claimsVerification(a.description(), a.suggestedCode(), a.recommendation())) f.assumptions.add("The model claimed to have verified the correction; this tool has NOT compiled or tested it.");
      f.analyzer = "LLM";
      f.ruleId = "LLM";
      f.source = FindingSource.LLM;
      f.evidenceStrength = EvidenceStrength.WEAK;
      f.validationStatus = ValidationStatus.AI_SCHEMA_VALIDATED;
      f.fileName = null;
      f.provenance.add("LLM:" + model);
      extra.add(f);
    }
    return new ValidatedAiResponse(summary, enr, extra, orEmpty(r.recommendations()).stream().limit(15).map(s -> cap(s, "recommendation", warnings)).toList(),
        orEmpty(r.limitations()).stream().limit(15).map(s -> cap(s, "limitation", warnings)).toList(), warnings);
  }

  private String reject(AiReviewResponse.Additional a, int totalLines) {
    if (a == null) return "null entry";
    if (blank(a.title()) || blank(a.description()) || blank(a.rootCause())) return "missing title, description or rootCause";
    if (Category.parse(a.category()) == null) return "unsupported category '" + a.category() + "'";
    if (Severity.parse(a.severity()) == null) return "unsupported severity '" + a.severity() + "'";
    if (a.startLine() == null || a.endLine() == null || a.startLine() < 1 || a.endLine() < a.startLine() || a.endLine() > totalLines) return "invalid line range";
    if (blank(a.evidence())) return "no supporting evidence";
    return null;
  }

  static String extractJson(String raw) {
    String s = raw.strip();
    if (s.startsWith("```")) s = s.replaceFirst("^```[a-zA-Z]*\\s*", "").replaceFirst("\\s*```\\s*$", "");
    int a = s.indexOf('{'), b = s.lastIndexOf('}');
    if (a < 0 || b <= a) throw new AiResponseException("No JSON object found in AI response.");
    return s.substring(a, b + 1);
  }

  private static boolean claimsVerification(String... texts) { for (String t : texts) if (t != null && VERIFICATION_CLAIM.matcher(t).find()) return true; return false; }
  private static boolean blank(String s) { return s == null || s.isBlank(); }
  private static String emptyToNull(String s) { return blank(s) ? null : s; }
  private static <T> List<T> orEmpty(List<T> l) { return l == null ? List.of() : l; }

  private static String cap(String s, String field, List<String> warnings) {
    if (s == null) return null;
    if (s.length() <= MAX_FIELD) return s;
    warnings.add("Field '" + field + "' was truncated to " + MAX_FIELD + " characters.");
    return s.substring(0, MAX_FIELD);
  }
}
