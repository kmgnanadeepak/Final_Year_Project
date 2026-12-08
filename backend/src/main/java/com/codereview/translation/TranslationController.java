package com.codereview.translation;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/translations")
public class TranslationController {
  private final TranslationJobs jobs;
  public TranslationController(TranslationJobs jobs) { this.jobs = jobs; }

  @GetMapping("/languages")
  public List<TranslationLanguage.Description> languages() {
    return Arrays.stream(TranslationLanguage.values()).map(TranslationLanguage::description).toList();
  }
  @PostMapping @ResponseStatus(HttpStatus.ACCEPTED)
  public TranslationJobs.View start(@RequestBody TranslationEngine.Request request) { return jobs.start(request); }
  @GetMapping("/{id}")
  public TranslationJobs.View get(@PathVariable UUID id) { return jobs.get(id); }
  @DeleteMapping("/{id}")
  public TranslationJobs.View cancel(@PathVariable UUID id) { return jobs.cancel(id); }
}
