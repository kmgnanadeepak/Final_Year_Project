package com.codereview.review;

import com.codereview.common.ReviewMode;
import com.codereview.config.AppProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/** Bounded in-memory store: expired reviews are dropped and, above max-stored, the oldest finished reviews are evicted. Active reviews are never evicted. */
@Repository
public class InMemoryReviewRepository implements ReviewRepository {
  private final ConcurrentHashMap<UUID, Review> store = new ConcurrentHashMap<>();
  private final int maxStored;
  private final Duration ttl;

  public InMemoryReviewRepository(AppProperties props) {
    this.maxStored = Math.max(1, props.review().maxStored());
    this.ttl = Duration.ofMinutes(props.review().ttlMinutes());
  }

  @Override
  public Review save(Review r) {
    evict();
    store.put(r.id, r);
    return r;
  }

  @Override
  public Optional<Review> findById(UUID id) {
    Review r = store.get(id);
    if (r != null && !r.isActive() && r.createdAt.plus(ttl).isBefore(Instant.now())) { store.remove(id); return Optional.empty(); }
    return Optional.ofNullable(r);
  }

  @Override
  public Optional<Review> findActiveByHash(String fileName, String hash, ReviewMode mode) {
    return store.values().stream().filter(r -> r.isActive() && r.fileName.equals(fileName) && r.sourceCodeHash.equals(hash) && r.reviewMode == mode).findFirst();
  }

  @Override public int count() { return store.size(); }

  @Override public List<Review> findAll() { return List.copyOf(store.values()); }

  @Override public void remove(UUID id) { store.remove(id); }

  @Override public void removeFinished() { store.values().removeIf(r -> !r.isActive()); }

  private void evict() {
    Instant limit = Instant.now().minus(ttl);
    store.values().removeIf(r -> !r.isActive() && r.createdAt.isBefore(limit));
    while (store.size() >= maxStored) {
      Optional<Review> oldest = store.values().stream().filter(r -> !r.isActive()).min(Comparator.comparing(r -> r.createdAt));
      if (oldest.isEmpty()) break;
      store.remove(oldest.get().id);
    }
  }
}
