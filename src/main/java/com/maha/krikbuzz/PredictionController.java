package com.maha.krikbuzz;

import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}")
public class PredictionController {
  private static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");
  record Req(int innings, int over, String bucket) {}

  private final PredictionRepository preds;
  private final BallRepository balls;
  private final UserRepository users;
  private final SimulatorService sim;

  public PredictionController(PredictionRepository preds, BallRepository balls,
                              UserRepository users, SimulatorService sim) {
    this.preds = preds; this.balls = balls; this.users = users; this.sim = sim;
  }

  @PostMapping("/predictions")
  public ResponseEntity<?> predict(@PathVariable String id, @RequestBody Req r, Authentication auth) {
    if (!BUCKETS.contains(r.bucket()))
      return ResponseEntity.badRequest().body(Map.of("error", "bad bucket"));
    return sim.whileNoBall(() -> {
      int[] next = nextOver(id);
      if (r.innings() != next[0] || r.over() != next[1])
        return ResponseEntity.status(409).body(Map.of("error", "only the next over is open",
            "innings", next[0], "over", next[1]));
      Prediction p = new Prediction();
      p.userId = Long.valueOf(auth.getName());
      p.matchId = id; p.innings = r.innings(); p.overNo = r.over(); p.bucket = r.bucket();
      try { preds.save(p); }
      catch (DataIntegrityViolationException e) {
        return ResponseEntity.status(409).body(Map.of("error", "already predicted"));
      }
      return ResponseEntity.ok(Map.of("status", "accepted"));
    });
  }

  private int[] nextOver(String matchId) {
    var last = balls.findTopByMatchIdOrderBySeqDesc(matchId);
    if (last.isEmpty()) return new int[] {1, 0};
    int innings = last.get().innings;
    long wickets = balls.findByMatchIdAndInningsOrderBySeqAsc(matchId, innings)
        .stream().filter(b -> b.wicket).count();
    int over = last.get().overNo + 1;
    return (over >= 20 || wickets >= 10) ? new int[] {innings + 1, 0} : new int[] {innings, over};
  }

  @GetMapping("/leaderboard")
  public List<Map<String, Object>> leaderboard(@PathVariable String id) {
    var last = balls.findTopByMatchIdOrderBySeqDesc(id);
    if (last.isEmpty()) return List.of();
    int liveInnings = last.get().innings;
    Map<Integer, List<Ball>> cache = new HashMap<>();
    Map<Long, Integer> totals = new HashMap<>();

    for (Prediction p : preds.findByMatchId(id)) {
      var over = cache.computeIfAbsent(p.innings,
              i -> balls.findByMatchIdAndInningsOrderBySeqAsc(id, i))
          .stream().filter(b -> b.overNo == p.overNo).toList();
      boolean closed = over.stream().filter(b -> b.legal).count() == 6 || p.innings < liveInnings;
      int points = 0;
      if (closed && !over.isEmpty()) {
        int runs = over.stream().mapToInt(b -> b.runs + b.extras).sum();
        int actual = runs <= 5 ? 0 : runs <= 10 ? 1 : 2;
        int diff = Math.abs(actual - BUCKETS.indexOf(p.bucket));
        points = diff == 0 ? 10 : diff == 1 ? 3 : 0;
      }
      totals.merge(p.userId, points, Integer::sum);
    }

    return totals.entrySet().stream()
        .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed())
        .map(e -> Map.<String, Object>of(
            "name", users.findById(e.getKey()).map(u -> u.name).orElse("unknown"),
            "points", e.getValue()))
        .toList();
  }
}