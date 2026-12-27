package com.maha.krikbuzz;

import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ScoreService {
  private final BallRepository repo;

  public ScoreService(BallRepository repo) { this.repo = repo; }

  public Map<String, Object> score(String matchId) {
    int innings = repo.findTopByMatchIdOrderBySeqDesc(matchId).map(b -> b.innings).orElse(1);
    int runs = 0, wickets = 0, legal = 0;
    for (Ball b : repo.findByMatchIdAndInningsOrderBySeqAsc(matchId, innings)) {
      runs += b.runs + b.extras;
      if (b.wicket) wickets++;
      if (b.legal) legal++;
    }
    double rr = legal == 0 ? 0.0 : Math.round(runs * 600.0 / legal) / 100.0;
    return Map.of("matchId", matchId,  "lastSeq", repo.findTopByMatchIdOrderBySeqDesc(matchId).map(b -> b.seq).orElse(0),"innings", innings, "runs", runs, "wickets", wickets,
        "overs", (legal / 6) + "." + (legal % 6), "runRate", rr);
  }
}