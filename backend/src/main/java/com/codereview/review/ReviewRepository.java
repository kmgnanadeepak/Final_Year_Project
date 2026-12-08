package com.codereview.review;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Storage abstraction for the current reviews. The only implementation is in memory and bounded. */
public interface ReviewRepository {
  Review save(Review review);
  Optional<Review> findById(UUID id);
  List<Review> findAll();
  Optional<Review> findActiveByHash(String fileName, String hash, com.codereview.common.ReviewMode mode);
  int count();
  void remove(UUID id);
  void removeFinished();
}
