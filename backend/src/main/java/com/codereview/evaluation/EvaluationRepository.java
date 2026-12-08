package com.codereview.evaluation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Storage abstraction for experiment results; the implementation is in memory and bounded. */
public interface EvaluationRepository {
  EvaluationExperiment save(EvaluationExperiment e);
  List<EvaluationExperiment> findAllByOrderByCreatedAtDesc();
  Optional<EvaluationExperiment> findById(UUID id);
}
