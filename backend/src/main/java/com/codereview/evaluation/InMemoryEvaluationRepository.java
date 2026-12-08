package com.codereview.evaluation;

import com.codereview.config.AppProperties;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Keeps the most recent experiment rows (max-stored) in memory. Results of a run are also written to evaluation/results by EvaluationService for the report. */
@Repository
public class InMemoryEvaluationRepository implements EvaluationRepository {
  private final List<EvaluationExperiment> rows = new ArrayList<>();
  private final int max;

  public InMemoryEvaluationRepository(AppProperties props) { this.max = Math.max(3, props.evaluation().maxStored()); }

  @Override
  public synchronized EvaluationExperiment save(EvaluationExperiment e) {
    rows.removeIf(x -> x.id.equals(e.id));
    rows.add(e);
    rows.sort(Comparator.comparing((EvaluationExperiment x) -> x.createdAt).reversed());
    while (rows.size() > max) rows.remove(rows.size() - 1);
    return e;
  }

  @Override public synchronized List<EvaluationExperiment> findAllByOrderByCreatedAtDesc() { return new ArrayList<>(rows); }
  @Override public synchronized Optional<EvaluationExperiment> findById(UUID id) { return rows.stream().filter(x -> x.id.equals(id)).findFirst(); }
}
