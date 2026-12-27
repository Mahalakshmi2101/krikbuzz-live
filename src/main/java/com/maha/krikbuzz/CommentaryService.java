package com.maha.krikbuzz;

import java.util.*;
import java.util.concurrent.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class CommentaryService {
  private final BallRepository repo;
  private final LlmClient llm;
  private final MatchSocketHandler socket;
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private volatile int lastSeq = 0;
  private Future<?> running;

  public CommentaryService(BallRepository repo, LlmClient llm, MatchSocketHandler socket) {
    this.repo = repo; this.llm = llm; this.socket = socket;
  }

  public static String outcome(Ball b) {
    if (b.wicket) return "WICKET";
    if (b.extraType != null) return b.extraType;
    return b.runs == 4 ? "FOUR" : b.runs == 6 ? "SIX" : b.runs + " run(s)";
  }

  public static String template(Ball b) {
    return b.bowler + " to " + b.batter + ": " + outcome(b);
  }

  @Scheduled(fixedDelay = 300000)
  public void schedule() {   // returns at once, so the simulator never waits
    if (socket.hasFans("demo") && (running == null || running.isDone()))
      running = worker.submit(this::rewrite);
  }

  private void rewrite() {
    try {
      var latest = repo.findTopByMatchIdOrderBySeqDesc("demo");
      if (latest.isEmpty()) return;
      var balls = repo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
          "demo", Math.max(lastSeq, latest.get().seq - 12));
      if (balls.isEmpty()) return;

      Map<Integer, Ball> bySeq = new HashMap<>();
      StringBuilder input = new StringBuilder();
      for (Ball b : balls) {
        bySeq.put(b.seq, b);
        input.append(b.seq).append('|').append(template(b)).append('\n');
      }
      String out = llm.ask("Write one short, lively cricket commentary line for each input line. "
          + "Reply only as id|line. Use only the facts given. Never write digits.", input.toString());

      for (String line : out.split("\n")) {
        String[] p = line.split("\\|", 2);
        if (p.length != 2 || !p[0].trim().matches("\\d{1,9}")) continue;
        Ball b = bySeq.get(Integer.parseInt(p[0].trim()));
        String text = p[1].trim();
        if (b == null || text.isEmpty() || text.length() > 200 || text.matches(".*\\d.*")) continue;
        b.commentary = text;
        repo.save(b);
        socket.broadcast("demo", Map.of("type", "commentary", "seq", b.seq, "text", text));
      }
      lastSeq = balls.get(balls.size() - 1).seq;
    } catch (Exception e) {
      // LLM failed: the template lines stay
    }
  }
}