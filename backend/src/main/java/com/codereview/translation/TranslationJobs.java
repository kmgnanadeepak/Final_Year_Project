package com.codereview.translation;

import com.codereview.ai.provider.AiProviderException;
import com.codereview.config.AppProperties;
import com.codereview.exception.ApiException;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

@Service
public class TranslationJobs {
  public record Failure(String path, String message) {}
  public record View(UUID id, String status, int total, int processed, String currentFile,
      List<TranslationEngine.Result> results, List<Failure> failures) {}
  private static class Job {
    final UUID id = UUID.randomUUID();
    final int total;
    final List<TranslationEngine.Result> results = new ArrayList<>();
    final List<Failure> failures = new ArrayList<>();
    String status = "PENDING", current;
    Instant finished;
    Future<?> task;

    Job(int total) { this.total = total; }
    synchronized View view() {
      return new View(id, status, total, results.size()+failures.size(), current,
          List.copyOf(results), List.copyOf(failures));
    }
    synchronized void finish(String state) { current = null; status = state; finished = Instant.now(); }
  }
  private final Map<UUID,Job> jobs = new LinkedHashMap<>();
  private final TranslationEngine engine;
  private final ThreadPoolTaskExecutor workers;
  private final int maxJobs;
  private final Duration retention;

  public TranslationJobs(TranslationEngine engine, @Qualifier("reviewExecutor") ThreadPoolTaskExecutor workers, AppProperties props) {
    this.engine = engine; this.workers = workers;
    this.maxJobs = Math.clamp(props.review().maxStored(),1,12);
    retention = Duration.ofMinutes(Math.max(1, props.review().ttlMinutes()));
  }

  public synchronized View start(TranslationEngine.Request request) {
    var files = engine.plan(request);
    if (!engine.available()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_NOT_CONFIGURED", "Set GEMINI_API_KEY on the backend to translate code.");
    clean();
    if (jobs.size() >= maxJobs) {
      var evict = jobs.values().stream().filter(j -> { synchronized(j) { return j.finished != null; } }).findFirst();
      evict.ifPresent(j -> jobs.remove(j.id));
    }
    if (jobs.size() >= maxJobs) throw busy();
    Job job = new Job(files.size());
    jobs.put(job.id, job);
    try { job.task = workers.submit(() -> run(job, files, TranslationLanguage.parse(request.targetLanguage()))); }
    catch (RejectedExecutionException e) { jobs.remove(job.id); throw busy(); }
    return job.view();
  }
  private void run(Job job, List<TranslationEngine.FilePlan> files, TranslationLanguage target) {
    Map<String,String> mappings = new LinkedHashMap<>();
    String providerFailure = null;
    for (var file : files) {
      synchronized (job) {
        if (job.finished != null) return;
        job.status = "PROCESSING"; job.current = file.source().path();
      }
      TranslationEngine.Result result = null;
      String failure = providerFailure;
      if (failure == null) {
        try { result = engine.translate(file, files, target, mappings); }
        catch (AiProviderException e) {
          failure = e.getMessage();
          if (e.kind() != AiProviderException.Kind.INVALID_RESPONSE) providerFailure = "Skipped after provider failure: " + failure;
        }
        catch (ApiException e) { failure = e.getMessage(); }
        catch (RuntimeException e) { failure = "Translation could not complete for this file."; }
      }
      synchronized (job) {
        if (job.finished != null) return;
        if (result == null) job.failures.add(new Failure(file.source().path(), failure));
        else {
          job.results.add(result);
          // Keys are module-qualified so unrelated classes can use the same source method name.
          for (var id : result.identifierMap().entrySet()) {
            if (mappings.size() >= 32) break;
            mappings.put(file.source().path() + "#" + id.getKey(), id.getValue());
          }
        }
      }
    }
    synchronized (job) {
      if (job.finished == null) job.finish(job.failures.isEmpty() ? "COMPLETED" : job.results.isEmpty() ? "FAILED" : "PARTIALLY_COMPLETED");
    }
  }
  private ApiException busy() { return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "QUEUE_FULL", "The translation queue is full. Try again shortly."); }
  public synchronized View get(UUID id) { return lookup(id).view(); }
  public synchronized View cancel(UUID id) {
    Job job = lookup(id);
    synchronized(job) {
      if (job.finished == null) { job.finish("CANCELLED"); job.task.cancel(true); }
      return job.view();
    }
  }
  private Job lookup(UUID id) {
    clean();
    var job = jobs.get(id);
    if (job == null) throw new ApiException(HttpStatus.NOT_FOUND, "TRANSLATION_NOT_FOUND", "The translation job is missing or expired.");
    return job;
  }
  private void clean() {
    Instant cutoff = Instant.now().minus(retention);
    jobs.values().removeIf(j -> { synchronized(j) { return j.finished != null && j.finished.isBefore(cutoff); } });
  }
}
