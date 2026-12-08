package com.codereview.project;

import com.codereview.ai.AiAnalysisService;
import com.codereview.ai.prompt.SecretRedactor;
import com.codereview.ai.provider.AiProviderException;
import com.codereview.ai.response.*;
import com.codereview.common.*;
import com.codereview.config.AppProperties;
import com.codereview.context.ContextBundle;
import com.codereview.parser.ParseOutcome;
import com.codereview.review.FindingMerger;
import com.codereview.review.ReviewPipeline;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
final class ProjectFileReviewer {
  record Report(List<ProjectReports.Issue> issues,String status,String message) {}
  private final ReviewPipeline pipeline;
  private final AiAnalysisService ai;
  private final SecretRedactor secrets;
  private final int budget;

  ProjectFileReviewer(ReviewPipeline pipeline,AiAnalysisService ai,SecretRedactor secrets,AppProperties props) {
    this.pipeline=pipeline; this.ai=ai; this.secrets=secrets; budget=Math.max(1000,props.ai().contextMaxChars());
  }

  Report analyze(String path, String neighbors, ProjectIndex index, ReviewMode mode, Runnable checkpoint) {
    String source=index.sources.get(path), filename=path.substring(path.lastIndexOf('/')+1);
    ParseOutcome parse=index.parsed.get(path);
    String[] original=source.split("\\r?\\n",-1);
    List<Finding> findings=new ArrayList<>();
    String status="COMPLETED";
    List<String> messages=new ArrayList<>();
    if (mode!=ReviewMode.AI_ONLY || !parse.success()) {
      var outcome=pipeline.analyzeIndexedStatic(filename,source,parse);
      status=outcome.status().name();
      findings.addAll(outcome.findings());
      if (outcome.statusMessage()!=null) messages.add(outcome.statusMessage());
    }
    if (mode!=ReviewMode.STATIC_ONLY) {
      var redacted=secrets.redact(source);
      String[] lines=redacted.text().split("\\r?\\n",-1);
      String context=secrets.redact(neighbors).text();
      int successes=0;
      Map<String,AiReviewResponse.Enrichment> enrichments=new LinkedHashMap<>();
      List<Finding> extra=new ArrayList<>();
      for (Chunk chunk : chunks(lines,parse)) {
        checkpoint.run();
        List<Finding> batch=findings.stream().filter(f -> f.startLine>=chunk.first() && f.startLine<=chunk.last() && f.category!=Category.SYNTAX).limit(30).map(this::safeSummary).toList();
        String code=chunk.code()+"\n--- Related declarations (context only; report locations in the primary file only) ---\n"+context;
        var bundle=new ContextBundle(code,chunk.first()==1 && chunk.last()==lines.length,List.of(),List.of(),
            "Primary file lines " + chunk.first()+" through "+chunk.last()+" of "+lines.length);
        try {
          var raw=ai.call(path,lines.length,mode,batch,bundle,redacted.count(),parse.success());
          var validated=ai.validate(raw.result().text(),original,batch);
          enrichments.putAll(validated.enrichments());
          extra.addAll(validated.additionalFindings().stream().filter(f -> f.startLine>=chunk.first() && f.endLine<=chunk.last()).toList());
          successes++;
        } catch (AiProviderException | AiResponseException ex) {
          messages.add("AI review stopped at lines "+chunk.first()+"–"+chunk.last()+": "+ex.getMessage());
          status=successes>0 || !status.equals("FAILED") && mode==ReviewMode.HYBRID || !findings.isEmpty() ? "PARTIALLY_COMPLETED":"FAILED";
          break;
        }
      }
      findings=FindingMerger.merge(findings,new ValidatedAiResponse(null,enrichments,extra,List.of(),List.of(),List.of()),ai.modelName(),original);
    }
    var issues=findings.stream().map(f -> ProjectReports.issue(path,f,index,List.of())).toList();
    return new Report(issues,status,messages.isEmpty()?null:String.join(" ",messages));
  }

  private Finding safeSummary(Finding f) {
    Finding s=new Finding();
    s.id=f.id; s.analyzer=f.analyzer; s.ruleId=f.ruleId; s.category=f.category; s.severity=f.severity;
    s.startLine=f.startLine; s.endLine=f.endLine;
    String description=secrets.redact(Objects.toString(f.description,"")).text();
    s.description=description.substring(0,Math.min(200,description.length()));
    return s;
  }

  record Chunk(int first,int last,String code) {}
  /** Keep complete lines and prefer the last complete method within the primary-source budget. */
  private List<Chunk> chunks(String[] lines,ParseOutcome parse) {
    Set<Integer> boundaries=new HashSet<>();
    if (parse.structure()!=null) parse.structure().types().forEach(t -> t.methods().forEach(m -> boundaries.add(m.endLine())));
    List<Chunk> chunks=new ArrayList<>();
    for (int from=0;from<lines.length;) {
      int last=from, split=-1, length=0;
      while (last<lines.length) {
        int cost=lines[last].length()+10;
        if (last>from && length+cost>budget/2) break;
        length+=cost; last++;
        if (boundaries.contains(last)) split=last;
      }
      if (last<lines.length && split>from) last=split;
      StringBuilder numbered=new StringBuilder();
      for (int i=from;i<last;i++) numbered.append(i+1).append("| ").append(lines[i]).append('\n');
      chunks.add(new Chunk(from+1,last,numbered.toString())); from=last;
    }
    return chunks;
  }
}
