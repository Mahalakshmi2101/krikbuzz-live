package com.maha.krikbuzz;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {
  List<Prediction> findByMatchId(String matchId);
}