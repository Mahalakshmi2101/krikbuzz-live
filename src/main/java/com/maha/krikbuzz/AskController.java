package com.maha.krikbuzz;

import java.util.*;
import java.util.function.*;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}")
public class AskController {
  record Req(String question) {}
  private static final String REFUSE = "I can't answer that from the match data.";

  private final BallRepository repo;
  private final ScoreService score;
  private final LlmClient llm;

  public AskController(BallRepository repo, ScoreService score, LlmClient llm) {
    this.repo = repo; this.score = score; this.llm = llm;
  }

  @PostMapping("/ask")
  public Map<String, String> ask(@PathVariable String id, @RequestBody Req r) {
    String q = r.question() == null ? "" : r.question().trim();
    if (q.isEmpty() || q.length() > 200) return Map.of("answer", REFUSE);
    return Map.of("answer", answer(id, classify(q)));
  }

  private String classify(String q) {
    try {
      return llm.ask("Classify a question about the CURRENT innings. Reply with exactly one of: "
          + "TOP_SCORER, TOP_BOWLER, SCORE, FOURS, SIXES, UNKNOWN. "
          + "UNKNOWN covers predictions, other matches, earlier innings, single players and anything else.", q)
          .trim().toUpperCase();
    } catch (Exception e) {
      String s = q.toLowerCase();   // fallback when the LLM is down
      if (s.contains("top scorer")) return "TOP_SCORER";
      if (s.equals("what is the score?")) return "SCORE";
      return "UNKNOWN";
    }
  }

  private String answer(String id, String intent) {
    var last = repo.findTopByMatchIdOrderBySeqDesc(id);
    if (last.isEmpty()) return REFUSE;
    var balls = repo.findByMatchIdAndInningsOrderBySeqAsc(id, last.get().innings);
    var s = score.score(id);
    return switch (intent) {
      case "TOP_SCORER" -> top(balls, b -> true, b -> b.batter, b -> b.runs, "runs");
      case "TOP_BOWLER" -> top(balls, b -> b.wicket, b -> b.bowler, b -> 1, "wicket(s)");
      case "SCORE" -> s.get("runs") + "/" + s.get("wickets") + " after " + s.get("overs")
          + " overs, run rate " + s.get("runRate") + ".";
      case "FOURS" -> balls.stream().filter(b -> b.runs == 4).count() + " fours this innings.";
      case "SIXES" -> balls.stream().filter(b -> b.runs == 6).count() + " sixes this innings.";
      default -> REFUSE;
    };
  }

  private String top(List<Ball> balls, Predicate<Ball> filter, Function<Ball, String> name,
                     ToIntFunction<Ball> value, String unit) {
    Map<String, Integer> totals = balls.stream().filter(filter)
        .collect(Collectors.groupingBy(name, Collectors.summingInt(value)));
    if (totals.isEmpty()) return "No " + unit + " yet this innings.";
    int max = Collections.max(totals.values());
    String names = totals.entrySet().stream().filter(e -> e.getValue() == max)
        .map(Map.Entry::getKey).sorted().collect(Collectors.joining(", "));
    return names + " with " + max + " " + unit + " this innings.";
  }
}