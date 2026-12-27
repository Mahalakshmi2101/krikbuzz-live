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

    int runs = 0, wickets = 0, legal = 0;
    Map<String, Integer> bat = new HashMap<>(), bowl = new HashMap<>();
    for (Ball b : repo.findByMatchIdAndInningsOrderBySeqAsc(id, done)) {
      runs += b.runs + b.extras;
      if (b.legal) legal++;
      bat.merge(b.batter, b.runs, Integer::sum);
      if (b.wicket) { wickets++; bowl.merge(b.bowler, 1, Integer::sum); }
    }
    String facts = "Score " + runs + "/" + wickets + " in " + legal / 6 + "." + legal % 6
        + " overs. Top batter: " + top(bat, " runs") + ". Top bowler: " + top(bowl, " wickets") + ".";
    try {
      String a = llm.ask("Summarise this cricket innings in two sentences using ONLY the FACTS. "
          + "Write numbers as digits, copied exactly. Do no arithmetic.", facts).trim();
      Set<String> known = NUMBER.matcher(facts).results().map(m -> m.group()).collect(java.util.stream.Collectors.toSet());
      if (!a.isEmpty() && NUMBER.matcher(a).results().allMatch(m -> known.contains(m.group()))) {
        cache.put(key, a);
        return Map.of("summary", a);
      }
    } catch (Exception e) {
      // fall through to the plain facts
    }
    return Map.of("summary", facts);
  }

  private String top(Map<String, Integer> m, String unit) {
    return m.entrySet().stream().max(Map.Entry.comparingByValue())
        .map(e -> e.getKey() + " with " + e.getValue() + unit).orElse("none");
  }
}
