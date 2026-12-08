package com.codereview.review;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/** Volatile in-memory store of AI execution records. */
@Repository
public class AiExecutionRepository {
  private final Map<UUID, AiExecutionEntity> store = new ConcurrentHashMap<>();

  public AiExecutionEntity save(AiExecutionEntity e) { store.put(e.id, e); return e; }
  public List<AiExecutionEntity> findByReviewId(UUID reviewId) { return store.values().stream().filter(e -> e.reviewId.equals(reviewId)).toList(); }
  public void deleteByReviewId(UUID reviewId) { store.values().removeIf(e -> e.reviewId.equals(reviewId)); }
}
