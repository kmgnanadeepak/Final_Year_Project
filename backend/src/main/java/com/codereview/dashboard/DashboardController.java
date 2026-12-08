package com.codereview.dashboard;

import com.codereview.common.ReviewStatus;
import com.codereview.review.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.Comparator;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** All numbers are computed from the in-memory review store; nothing here is hard-coded or sample data. */
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
  private static final List<ReviewStatus> DONE = List.of(ReviewStatus.COMPLETED, ReviewStatus.PARTIALLY_COMPLETED);
  private final ReviewRepository reviews;
  private final ReviewIssueRepository issues;
  private final ReviewService service;

  public DashboardController(ReviewRepository reviews, ReviewIssueRepository issues, ReviewService service) { this.reviews = reviews; this.issues = issues; this.service = service; }

  @GetMapping("/summary")
  public Map<String, Object> summary() {
    Map<String, Long> sev = toMap(issues.countBySeverity(DONE));
    List<Review> done = reviews.findAll().stream().filter(r -> DONE.contains(r.status)).toList();
    OptionalDouble avg = done.stream().filter(r -> r.analysisDurationMs != null).mapToLong(r -> r.analysisDurationMs).average();
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("completedReviews", done.size());
    m.put("failedReviews", reviews.findAll().stream().filter(r -> r.status == ReviewStatus.FAILED).count());
    m.put("totalIssues", sev.values().stream().mapToLong(Long::longValue).sum());
    m.put("criticalIssues", sev.getOrDefault("CRITICAL", 0L));
    m.put("highIssues", sev.getOrDefault("HIGH", 0L));
    m.put("averageDurationMs", avg.isPresent() ? avg.getAsDouble() : null);
    m.put("recentReviews", reviews.findAll().stream().sorted(Comparator.comparing((Review r) -> r.createdAt).reversed()).limit(6).map(r -> service.status(r.id)).toList());
    return m;
  }

  @GetMapping("/statistics")
  public Map<String, Object> statistics() {
    List<Review> done = reviews.findAll().stream().filter(r -> DONE.contains(r.status)).toList();
    Map<String, Long> modes = done.stream().collect(Collectors.groupingBy(r -> r.reviewMode.name(), TreeMap::new, Collectors.counting()));
    Instant from = Instant.now().minus(30, ChronoUnit.DAYS);
    Map<LocalDate, Long> perDay = done.stream().filter(r -> r.createdAt.isAfter(from)).collect(Collectors.groupingBy(r -> r.createdAt.atZone(ZoneOffset.UTC).toLocalDate(), TreeMap::new, Collectors.counting()));
    List<Map<String, Object>> trend = perDay.entrySet().stream().map(e -> Map.<String, Object>of("date", e.getKey().toString(), "reviews", e.getValue())).toList();
    return Map.of("severityDistribution", toMap(issues.countBySeverity(DONE)), "categoryDistribution", toMap(issues.countByCategory(DONE)), "modeDistribution", modes, "trend", trend);
  }

  private static Map<String, Long> toMap(List<Object[]> rows) {
    Map<String, Long> m = new TreeMap<>();
    rows.forEach(r -> m.put(r[0].toString(), (Long) r[1]));
    return m;
  }
}
