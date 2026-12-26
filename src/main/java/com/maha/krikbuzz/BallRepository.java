package com.maha.krikbuzz;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BallRepository extends JpaRepository<Ball, Long> {
  List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, int seq);
  List<Ball> findByMatchIdAndInningsOrderBySeqAsc(String matchId, int innings);
  Optional<Ball> findTopByMatchIdOrderBySeqDesc(String matchId);
}