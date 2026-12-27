package com.maha.krikbuzz;

import java.util.Random;
import java.util.function.Supplier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class SimulatorService {
  private static final String[] BATTERS = {"Rohit", "Gill", "Kohli", "Iyer", "Pant", "Hardik",
      "Dhoni", "Jadeja", "Axar", "Kuldeep", "Bumrah"};
  private static final String[] BOWLERS = {"Starc", "Cummins", "Hazlewood", "Zampa", "Maxwell"};

  private final BallRepository repo;
  private final ApplicationEventPublisher events;
  private final Random rnd = new Random();

  public SimulatorService(BallRepository repo, ApplicationEventPublisher events) {
    this.repo = repo; this.events = events;
  }

  @Scheduled(fixedRate = 2500)
  public void tickDemo() { nextBall("demo"); }

  public synchronized Ball nextBall(String matchId) {
    var last = repo.findTopByMatchIdOrderBySeqDesc(matchId);
    int seq = last.map(b -> b.seq + 1).orElse(1);
    int innings = last.map(b -> b.innings).orElse(1);
    int legal = 0, wickets = 0;
    int striker = 0, other = 1, next = 2;
    for (Ball b : repo.findByMatchIdAndInningsOrderBySeqAsc(matchId, innings)) {
      if (b.wicket) { wickets++; striker = next++; }
      else if (b.runs % 2 == 1) { int t = striker; striker = other; other = t; }
      if (b.legal) {
        legal++;
        if (legal % 6 == 0) { int t = striker; striker = other; other = t; }
      }
    }
    if (legal >= 120 || wickets >= 10) { innings++; legal = 0; striker = 0; }

    Ball b = new Ball();
    b.matchId = matchId; b.seq = seq; b.innings = innings;
    b.overNo = legal / 6; b.ballInOver = legal % 6 + 1;
    b.legal = true;
    b.batter = BATTERS[striker];
    b.bowler = BOWLERS[(legal / 6) % BOWLERS.length];

    int r = rnd.nextInt(100);
    if (r < 4) b.wicket = true;
    else if (r < 8) { b.extras = 1; b.extraType = "WIDE"; b.legal = false; }
    else if (r < 10) { b.extras = 1; b.extraType = "NO_BALL"; b.legal = false; }
    else if (r < 34) b.runs = 0;
    else if (r < 60) b.runs = 1;
    else if (r < 70) b.runs = 2;
    else if (r < 72) b.runs = 3;
    else if (r < 84) b.runs = 4;
    else if (r < 90) b.runs = 6;

    b.commentary = CommentaryService.template(b);
    repo.save(b);
    events.publishEvent(b);
    return b;
  }

  public synchronized <T> T whileNoBall(Supplier<T> work) {
    return work.get();
  }
}