package com.codereview.project;

import static com.codereview.project.ProjectReports.*;

import com.codereview.ai.AiAnalysisService;
import com.codereview.common.*;
import com.codereview.exception.ApiException;
import com.codereview.parser.JavaParserService;
import com.codereview.validation.SourceValidator;
import com.codereview.workspace.WorkspaceService;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

@Service
public class ProjectReviewService {
  private final WorkspaceService workspaces;
  private final JavaParserService parser;
  private final SourceValidator validator;
  private final ProjectFileReviewer reviewer;
  private final AiAnalysisService ai;
  private final ThreadPoolTaskExecutor executor;
  private final int maxNodes,timeoutSeconds;
  private final LinkedHashMap<UUID,Task> tasks = new LinkedHashMap<>();
  private final Map<CacheKey,ProjectFileReviewer.Report> cache = Collections.synchronizedMap(new LinkedHashMap<>(128,.75f,true) {
    @Override protected boolean removeEldestEntry(Map.Entry<CacheKey,ProjectFileReviewer.Report> entry) { return size()>128; }
  });

  private record CacheKey(UUID workspace,String path,ReviewMode mode,String hash) {}
  private static final class Task {
    final UUID id=UUID.randomUUID();
    final int total;
    final Instant created=Instant.now();
    String status="PENDING",stage="Queued",path,error;
    int processed;
    Result result;
    Future<?> future;
    Task(int total) { this.total=total; }
    synchronized boolean active() { return status.equals("PENDING") || status.equals("PROCESSING"); }
    synchronized Job snapshot() { return new Job(id,status,stage,path,total,processed,result,error); }
    synchronized void progress(String stage,String path) {
      if (!active() || Thread.currentThread().isInterrupted()) throw new CancellationException();
      status="PROCESSING"; this.stage=stage; this.path=path;
    }
    synchronized void finish(String status,Result result,String error) {
      if (active()) { this.status=status; this.result=result; this.error=error; stage="Finished"; path=null; }
    }
  }

  ProjectReviewService(WorkspaceService workspaces,JavaParserService parser,SourceValidator validator,ProjectFileReviewer reviewer,
      AiAnalysisService ai,@Qualifier("reviewExecutor") ThreadPoolTaskExecutor executor,
      @Value("${app.project.max-ast-nodes:400000}") int maxNodes,@Value("${app.project.timeout-seconds:900}") int timeoutSeconds) {
    this.workspaces=workspaces; this.parser=parser; this.validator=validator; this.reviewer=reviewer; this.ai=ai;
    this.executor=executor; this.maxNodes=maxNodes; this.timeoutSeconds=timeoutSeconds;
  }

  synchronized Job submit(UUID workspaceId,List<String> paths,ReviewMode mode) {
    WorkspaceService.Workspace ws=workspaces.get(workspaceId);
    Map<String,String> java=new LinkedHashMap<>();
    for (var f : ws.files()) if (f.path().endsWith(".java")) java.put(f.path(),f.content());
    if (mode!=ReviewMode.STATIC_ONLY && !ai.available())
      throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"AI_NOT_CONFIGURED","Configure GEMINI_API_KEY for AI review, or choose Static.");
    Set<String> selected=paths==null ? new LinkedHashSet<>(java.keySet()) : new LinkedHashSet<>(paths);
    if (selected.isEmpty() || !java.keySet().containsAll(selected))
      throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_SELECTION","Select one or more existing Java source files.");
    tasks.values().removeIf(t -> !t.active() && t.created.plus(Duration.ofMinutes(60)).isBefore(Instant.now()));
    if (tasks.size()>=12) tasks.values().stream().filter(t -> !t.active()).findFirst().ifPresent(t -> tasks.remove(t.id));
    if (tasks.size()>=12) throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"PROJECT_BUSY","Too many active project reviews.");
    Task t=new Task(selected.size());
    tasks.put(t.id,t);
    try {
      t.future=executor.submit(() -> run(t,ws.id(),ws.files().size()+ws.excludedCount(),java,selected,mode));
    } catch (RejectedExecutionException e) {
      tasks.remove(t.id);
      throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"PROJECT_BUSY","Review workers are busy.");
    }
    return t.snapshot();
  }

  private void run(Task t,UUID workspace,int totalFiles,Map<String,String> sources,Set<String> selected,ReviewMode mode) {
    long start=System.nanoTime();
    ProjectIndex index=new ProjectIndex(sources);
    List<FileReport> files=new ArrayList<>();
    List<Issue> issues=new ArrayList<>();
    boolean incomplete=false;
    try {
      index.build(parser,validator,maxNodes,path -> checkpoint(t,start,"Indexing sources and resolving symbols",path));
      if (mode!=ReviewMode.AI_ONLY) {
        checkpoint(t,start,"Checking cross-file relationships",null);
        issues.addAll(new CrossFileRules(index,selected).run());
      }
      for (String path : selected) {
        checkpoint(t,start,"Reviewing file",path);
        try {
          String failure=index.failures.get(path);
          if (failure!=null) throw new IllegalArgumentException(failure);
          if (issues.size()>=4000) throw new IllegalArgumentException("Report finding limit reached.");
          String neighbors=mode==ReviewMode.STATIC_ONLY?"":index.context(path,3500);
          CacheKey key=new CacheKey(workspace,path,mode,hash(sources.get(path),neighbors));
          var report=cache.get(key);
          boolean cached=report!=null;
          if (!cached) {
            report=reviewer.analyze(path,neighbors,index,mode,() -> checkpoint(t,start,"Reviewing AI context",path));
            if (report.status().equals("COMPLETED") && report.issues().size()<=64) cache.put(key,report);
          }
          int available=Math.min(4000-issues.size(),report.issues().size());
          issues.addAll(report.issues().subList(0,available));
          boolean limited=available<report.issues().size();
          files.add(new FileReport(path,limited?"PARTIALLY_COMPLETED":report.status(),limited?"Report finding limit reached.":report.message(),cached));
          incomplete|=limited || !report.status().equals("COMPLETED");
        } catch (CancellationException e) { throw e; }
        catch (RuntimeException | StackOverflowError e) {
          String reason=e instanceof IllegalArgumentException ? e.getMessage() : "File analysis failed ("+e.getClass().getSimpleName()+").";
          files.add(new FileReport(path,"FAILED",reason,false)); incomplete=true;
        }
        synchronized (t) { t.processed=files.size(); }
      }
      Result result=result(start,totalFiles,index,files,issues);
      t.finish(result.failedFiles()==selected.size()?"FAILED":incomplete?"PARTIALLY_COMPLETED":"COMPLETED",result,null);
    } catch (CancellationException e) {
      t.finish("CANCELLED",result(start,totalFiles,index,files,issues),e.getMessage());
    } catch (RuntimeException | StackOverflowError e) {
      t.finish(files.isEmpty()?"FAILED":"PARTIALLY_COMPLETED",result(start,totalFiles,index,files,issues),"Project analysis stopped ("+e.getClass().getSimpleName()+").");
    }
  }

  private void checkpoint(Task t,long started,String stage,String path) {
    t.progress(stage,path);
    if (System.nanoTime()-started>TimeUnit.SECONDS.toNanos(timeoutSeconds)) throw new CancellationException("Project review time limit reached.");
  }

  private Result result(long start,int total,ProjectIndex index,List<FileReport> files,List<Issue> issues) {
    int failed=(int)files.stream().filter(f -> f.status().equals("FAILED")).count();
    Map<Severity,Long> severity=new EnumMap<>(Severity.class);
    for (var issue:issues) severity.merge(issue.issue().severity(),1L,Long::sum);
    return new Result(List.copyOf(issues),List.copyOf(files),total,index.sources.size(),files.size()-failed,total-files.size(),failed,
        issues.stream().filter(i -> i.issue().source()==FindingSource.CROSS_FILE).count(),severity,(System.nanoTime()-start)/1_000_000,Set.copyOf(index.unresolved));
  }

  private String hash(String source,String neighbors) {
    try {
      MessageDigest digest=MessageDigest.getInstance("SHA-256");
      digest.update(source.getBytes(StandardCharsets.UTF_8)); digest.update((byte)0);
      return HexFormat.of().formatHex(digest.digest(neighbors.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
  }

  private synchronized Task task(UUID id) {
    Task t=tasks.get(id);
    if (t==null) throw new ApiException(HttpStatus.NOT_FOUND,"PROJECT_REVIEW_NOT_FOUND","Project review expired or does not exist.");
    return t;
  }
  Job get(UUID id) { return task(id).snapshot(); }
  Job cancel(UUID id) {
    Task t=task(id);
    synchronized(t) {
      if (t.active()) {
        t.finish("CANCELLED",null,"Cancelled by user.");
        t.future.cancel(true);
      }
      return t.snapshot();
    }
  }
}
