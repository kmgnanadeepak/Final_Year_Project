package com.codereview.review;

import com.codereview.common.ReviewStatus;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

/** Volatile in-memory issue store keyed by issue id; lookups are by owning review id. */
@Repository
public class ReviewIssueRepository {
  private final Map<UUID, ReviewIssue> store = new ConcurrentHashMap<>();

  public ReviewIssue save(ReviewIssue i) { store.put(i.id, i); return i; }

  public List<ReviewIssue> findByReviewId(UUID reviewId) { return store.values().stream().filter(i -> belongs(i, reviewId)).toList(); }

  public void deleteByReviewId(UUID reviewId) { store.values().removeIf(i -> belongs(i, reviewId)); }

  public List<Object[]> severitiesFor(Collection<UUID> ids) {
    Set<UUID> set = new HashSet<>(ids);
    return store.values().stream().filter(i -> i.review != null && set.contains(i.review.id)).map(i -> new Object[] {i.review.id, i.severity}).toList();
  }

  public List<Object[]> countBySeverity(Collection<ReviewStatus> st) { return countBy(st, i -> i.severity); }
  public List<Object[]> countByCategory(Collection<ReviewStatus> st) { return countBy(st, i -> i.category); }

  private List<Object[]> countBy(Collection<ReviewStatus> st, java.util.function.Function<ReviewIssue, Enum<?>> key) {
    return store.values().stream().filter(i -> i.review != null && st.contains(i.review.status))
        .collect(Collectors.groupingBy(key, Collectors.counting()))
        .entrySet().stream().map(e -> new Object[] {e.getKey(), e.getValue()}).toList();
  }

  private static boolean belongs(ReviewIssue i, UUID reviewId) { return i.review != null && i.review.id.equals(reviewId); }
}
