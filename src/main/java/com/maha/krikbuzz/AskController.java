package com.maha.krikbuzz;

import java.util.*;
import java.util.regex.Pattern;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}")
public class AskController {
  record Req(String question) {}
  private static final String REFUSE = "I can't answer that from the match data.";
  private static final Pattern NUMBER = Pattern.compile("\\d+(\\.\\d+)?");

  private final BallRepository repo;
  private final ScoreService score;
  private final LlmClient llm;

  public AskController(BallRepository repo, ScoreService score, LlmClient llm) {
    this.repo = repo; this.score = score; this.llm = llm;
  }

  @PostMapping("/ask")
  public Map<String, String> ask(@PathVariable String id, @RequestBody Req r) {
    String q = r.question() == null ? "" : r.question().trim();
    var last = repo.findTopByMatchIdOrderBySeqDesc(id);
    if (q.isEmpty() || q.length() > 200 || last.isEmpty()
        || q.toLowerCase().matches(".*\\b(will|predict)\\b.*"))
      return Map.of("answer", REFUSE);

    String facts = facts(id, last.get().innings);
    try {
      String a = llm.ask("Answer the cricket question using ONLY the FACTS. Use one or two short "
          + "sentences and write numbers as digits, copied from the FACTS. Do no new arithmetic. "
          + "If the FACTS do not contain the answer, reply UNKNOWN.\nFACTS:\n" + facts, q).trim();
      if (a.isEmpty() || a.length() > 300 || a.toUpperCase().contains("UNKNOWN") || !grounded(a, facts))
        return Map.of("answer", REFUSE);
      return Map.of("answer", a);
    } catch (Exception e) {
      return Map.of("answer", "AI is busy. " + facts.lines().findFirst().orElse(""));
    }
  }

  private boolean grounded(String answer, String facts) {
    Set<String> known = new HashSet<>();
    var f = NUMBER.matcher(facts);
    while (f.find()) known.add(f.group());
    var a = NUMBER.matcher(answer);
    while (a.find()) if (!known.contains(a.group())) return false;
    return true;
  }

  private String facts(String id, int innings) {
    var balls = repo.findByMatchIdAndInningsOrderBySeqAsc(id, innings);
    var s = score.score(id);
    Map<String, int[]> bat = new LinkedHashMap<>();   // runs, balls, fours, sixes
    Map<String, int[]> bowl = new LinkedHashMap<>();  // balls, runs, wickets
    Map<String, String> out = new HashMap<>();
    int extras = 0, fours = 0, sixes = 0;
    for (Ball b : balls) {
      int[] x = bat.computeIfAbsent(b.batter, k -> new int[4]);
      int[] y = bowl.computeIfAbsent(b.bowler, k -> new int[3]);
      x[0] += b.runs;
      if (b.legal) { x[1]++; y[0]++; }
      if (b.runs == 4) { x[2]++; fours++; }
      if (b.runs == 6) { x[3]++; sixes++; }
      y[1] += b.runs + b.extras;
      extras += b.extras;
      if (b.wicket) { y[2]++; out.put(b.batter, b.dismissal == null ? "out" : b.dismissal); }
    }
    StringBuilder t = new StringBuilder("Current innings score " + s.get("runs") + "/" + s.get("wickets")
        + " after " + s.get("overs") + " overs, run rate " + s.get("runRate") + ".\n");
    t.append("Extras " + extras + ", fours " + fours + ", sixes " + sixes + ".\n");
    bat.forEach((n, x) -> t.append("Batter " + n + ": " + x[0] + " runs, " + x[1] + " balls, "
        + x[2] + " fours, " + x[3] + " sixes, " + out.getOrDefault(n, "not out") + ".\n"));
    bowl.forEach((n, y) -> t.append("Bowler " + n + ": " + y[0] / 6 + "." + y[0] % 6 + " overs, "
        + y[1] + " runs conceded, " + y[2] + " wickets.\n"));
    if (innings % 2 == 0) {
      int first = repo.findByMatchIdAndInningsOrderBySeqAsc(id, innings - 1)
          .stream().mapToInt(b -> b.runs + b.extras).sum();
      int runs = (int) s.get("runs");
      t.append("First innings total " + first + ", target " + (first + 1)
          + ", runs still needed " + Math.max(0, first + 1 - runs) + ".\n");
    }
    return t.toString();
  }
}