package com.codereview.project;

import com.codereview.common.ReviewMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/project-reviews")
public class ProjectReviewController {
  private final ProjectReviewService service;
  ProjectReviewController(ProjectReviewService service) { this.service=service; }
  public record Request(@NotNull UUID workspaceId,@Size(max=5000) List<@NotBlank String> paths,@NotNull ReviewMode mode) {}

  @PostMapping @ResponseStatus(HttpStatus.ACCEPTED)
  public ProjectReports.Job submit(@Valid @RequestBody Request request) { return service.submit(request.workspaceId(),request.paths(),request.mode()); }
  @GetMapping("/{id}") public ProjectReports.Job get(@PathVariable UUID id) { return service.get(id); }
  @DeleteMapping("/{id}") public ProjectReports.Job cancel(@PathVariable UUID id) { return service.cancel(id); }
}
