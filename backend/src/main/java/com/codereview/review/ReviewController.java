package com.codereview.review;

import static com.codereview.review.ReviewDtos.*;

import com.codereview.report.PdfReportService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewController {
  private final ReviewService service;
  private final PdfReportService pdf;
  private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule()).disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).enable(com.fasterxml.jackson.databind.SerializationFeature.INDENT_OUTPUT);

  private final ReviewHistory history;

  public ReviewController(ReviewService service, PdfReportService pdf, ReviewHistory history) {
    this.service = service; this.pdf = pdf; this.history = history;
  }

  @GetMapping
  public ReviewHistory.Page list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String status,
      @RequestParam(defaultValue = "") String mode, @RequestParam(defaultValue = "createdAt") String sort,
      @RequestParam(defaultValue = "desc") String dir, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
    return history.list(q, status, mode, sort, dir, page, size);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID id) {
    service.delete(id);
  }

  @DeleteMapping
  public java.util.Map<String, Integer> clear() { return java.util.Map.of("deleted", service.clear()); }

  /** Asynchronous: returns 202 immediately; poll /status. */
  @PostMapping
  public ResponseEntity<ReviewSubmitted> submit(@Valid @RequestBody ReviewRequest req) {
    ReviewSubmitted s = service.submit(req);
    return ResponseEntity.accepted().header(HttpHeaders.LOCATION, "/api/v1/reviews/" + s.id()).body(s);
  }

  @GetMapping("/{id}") public ReviewDetail get(@PathVariable UUID id) { return service.detail(id); }
  @GetMapping("/{id}/status") public ReviewStatusDto status(@PathVariable UUID id) { return service.status(id); }

  @GetMapping("/{id}/issues")
  public List<IssueDto> issues(@PathVariable UUID id, @RequestParam(required = false) String severity, @RequestParam(required = false) String category, @RequestParam(required = false) String source,
      @RequestParam(required = false) String q, @RequestParam(required = false) String sort) {
    return service.issues(id, severity, category, source, q, sort);
  }

  @GetMapping("/{id}/export/json")
  public ResponseEntity<byte[]> exportJson(@PathVariable UUID id) throws Exception {
    ReviewDetail d = service.detail(id);
    return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"review-" + id + ".json\"").contentType(MediaType.APPLICATION_JSON).body(json.writeValueAsBytes(d));
  }

  @GetMapping("/{id}/export/pdf")
  public ResponseEntity<byte[]> exportPdf(@PathVariable UUID id) {
    byte[] bytes = pdf.render(service.detail(id));
    return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"review-" + id + ".pdf\"").contentType(MediaType.APPLICATION_PDF).body(bytes);
  }
}
