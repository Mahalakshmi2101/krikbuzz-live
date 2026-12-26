package com.maha.krikbuzz;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches")
public class MatchController {
  private final BallRepository repo;
  private final ScoreService score;
  private final SimulatorService sim;

  public MatchController(BallRepository repo, ScoreService score, SimulatorService sim) {
    this.repo = repo; this.score = score; this.sim = sim;
  }

  @GetMapping
  public List<Map<String, String>> matches() {
    return List.of(Map.of("id", "demo", "name", "Demo Match"));
  }

  @GetMapping("/{id}/balls")
  public Map<String, Object> balls(@PathVariable String id, @RequestParam(defaultValue = "0") int since) {
    return Map.of("balls", repo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(id, since));
  }

  @GetMapping("/{id}/score")
  public Map<String, Object> score(@PathVariable String id) { return score.score(id); }

  @PostMapping("/{id}/simulate")
  public Ball simulate(@PathVariable String id) { return sim.nextBall(id); }
}