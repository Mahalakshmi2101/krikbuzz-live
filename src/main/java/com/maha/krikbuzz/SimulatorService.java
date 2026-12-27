package com.maha.krikbuzz;

import org.springframework.beans.factory.annotation.Value;

import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class SimulatorService {
  // 0 India, 1 Pakistan, 2 Australia, 3 England
  private static final String[][] BATTERS = {
      {"Rohit", "Gill", "Kohli", "Iyer", "Pant", "Hardik", "Dhoni", "Jadeja", "Axar", "Kuldeep", "Bumrah"},
      {"Fakhar", "Saim", "Babar", "Rizwan", "Salman", "Shadab", "Nawaz", "Shaheen", "Naseem", "Haris", "Abrar"},
      {"Head", "Marsh", "Smith", "Labuschagne", "Maxwell", "Stoinis", "Carey", "Cummins", "Starc", "Zampa", "Hazlewood"},
      {"Salt", "Buttler", "Duckett", "Root", "Brook", "Bethell", "Curran", "Jacks", "Archer", "Rashid", "Wood"}};
  private static final String[][] BOWLERS = {
      {"Bumrah", "Siraj", "Kuldeep", "Axar", "Hardik"},
      {"Shaheen", "Naseem", "Haris", "Abrar", "Shadab"},
      {"Starc", "Hazlewood", "Cummins", "Zampa", "Maxwell"},
      {"Archer", "Wood", "Curran", "Rashid", "Jacks"}};
  private static final String[] KEEPERS = {"Pant", "Rizwan", "Carey", "Buttler"};
  private static final int[][] PAIRS = {{0,1}, {2,3}, {0,2}, {1,3}, {0,3}, {1,2}};
  private static final List<String> SPINNERS =
      List.of("Kuldeep", "Axar", "Abrar", "Shadab", "Zampa", "Maxwell", "Rashid", "Jacks");

  private final BallRepository repo;
  private final ApplicationEventPublisher events;
  private final Random rnd = new Random();

  public SimulatorService(BallRepository repo, ApplicationEventPublisher events) {
    this.repo = repo; this.events = events;
  }

   @Value("${simulator.enabled:true}") private boolean enabled;

  @Scheduled(fixedRate = 2500)
  public void tickDemo() { if (enabled) nextBall("demo"); }

  public synchronized Ball nextBall(String matchId) {
    var last = repo.findTopByMatchIdOrderBySeqDesc(matchId);
    int seq = last.map(b -> b.seq + 1).orElse(1);
    int innings = last.map(b -> b.innings).orElse(1);
    int legal = 0, wickets = 0, runs = 0;
    int striker = 0, other = 1, next = 2;
    for (Ball b : repo.findByMatchIdAndInningsOrderBySeqAsc(matchId, innings)) {
      runs += b.runs + b.extras;
      if (b.wicket) { wickets++; striker = next++; }
      else if (b.runs % 2 == 1) { int t = striker; striker = other; other = t; }
      if (b.legal) {
        legal++;
        if (legal % 6 == 0) { int t = striker; striker = other; other = t; }
      }
    }
    boolean chased = false;
    if (innings % 2 == 0) {
      int first = repo.findByMatchIdAndInningsOrderBySeqAsc(matchId, innings - 1)
          .stream().mapToInt(b -> b.runs + b.extras).sum();
      chased = runs > first;
    }
    if (legal >= 120 || wickets >= 10 || chased) { innings++; legal = 0; striker = 0; }

    int[] pair = PAIRS[((innings - 1) / 2) % PAIRS.length];
    int batting = pair[(innings - 1) % 2];
    int fielding = pair[innings % 2];

    Ball b = new Ball();
    b.matchId = matchId; b.seq = seq; b.innings = innings;
    b.overNo = legal / 6; b.ballInOver = legal % 6 + 1;
    b.legal = true;
    b.batter = BATTERS[batting][striker];
    b.bowler = BOWLERS[fielding][(legal / 6) % 5];

    int r = rnd.nextInt(100);
    if (r < 4) { b.wicket = true; b.dismissal = dismissal(fielding, b.bowler); }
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

  private String dismissal(int team, String bowler) {
    int kind = rnd.nextInt(SPINNERS.contains(bowler) ? 3 : 2);
    if (kind == 0) return "b " + bowler;
    if (kind == 2) return "st " + KEEPERS[team] + " b " + bowler;
    String catcher = BATTERS[team][rnd.nextInt(11)];
    return catcher.equals(bowler) ? "c & b " + bowler : "c " + catcher + " b " + bowler;
  }

  public synchronized <T> T whileNoBall(Supplier<T> work) {
    return work.get();
  }
}