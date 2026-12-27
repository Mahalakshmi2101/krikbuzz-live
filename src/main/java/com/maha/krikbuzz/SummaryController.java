package com.maha.krikbuzz;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.springframework.web.bind.annotation.*;

@RestController
public class SummaryController {
  private static final Pattern NUMBER = Pattern.compile("\\d+");
  private final BallRepository repo;
  private final LlmClient llm;
  private final Map<String, String> cache = new ConcurrentHashMap<>();

  public SummaryController(BallRepository repo, LlmClient llm) {
    this.repo = repo; this.llm = llm;
  }

  @GetMapping("/api/matches/{id}/summary")
  public Map<String, String> summary(@PathVariable String id) {
    int done = repo.findTopByMatchIdOrderBySeqDesc(id).map(b -> b.innings - 1).orElse(0);
    if (done < 1) return Map.of("summary", "No innings has finished yet.");
    String key = id + ":" + done;
    if (cache.containsKey(key)) return Map.of("summary", cache.get(key));

    int runs = 0, wickets = 0, legal = 0, fours = 0, sixes = 0;
    Map<String, Integer> bat = new HashMap<>(), bowl = new HashMap<>();
    for (Ball b : repo.findByMatchIdAndInningsOrderBySeqAsc(id, done)) {
      runs += b.runs + b.extras;
      if (b.legal) legal++;
      if (b.runs == 4) fours++;
      if (b.runs == 6) sixes++;
      bat.merge(b.batter, b.runs, Integer::sum);
      if (b.wicket) { wickets++; bowl.merge(b.bowler, 1, Integer::sum); }
    }
    String score = "Score " + runs + "/" + wickets + " in " + legal / 6 + "." + legal % 6 + " overs.";
    String highlights = "1. Top batter: " + top(bat, " runs")
        + "\n2. Top bowler: " + top(bowl, " wickets")
        + "\n3. Boundaries: fours " + fours + ", sixes " + sixes;
    String facts = score + "\n" + highlights;
    try {
      String a = llm.ask("Summarise this cricket innings in one sentence using ONLY the FACTS. "
          + "Write numbers as digits, copied exactly. Do no arithmetic.", facts).trim();
      Set<String> known = new HashSet<>();
      NUMBER.matcher(facts).results().forEach(m -> known.add(m.group()));
      if (!a.isEmpty() && NUMBER.matcher(a).results().allMatch(m -> known.contains(m.group()))) {
        String full = a + "\n\nHighlights\n" + highlights;
        cache.put(key, full);
        return Map.of("summary", full);
      }
    } catch (Exception e) {
      // AI unavailable: show the facts
    }
    return Map.of("summary", score + "\n\nHighlights\n" + highlights);
  }

  private String top(Map<String, Integer> m, String unit) {
    return m.entrySet().stream().max(Map.Entry.comparingByValue())
        .map(e -> e.getKey() + " with " + e.getValue() + unit).orElse("none");
  }
}
