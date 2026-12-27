package com.maha.krikbuzz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class PredictionScoringTest {
  private Prediction guess(long user, String bucket) {
    Prediction p = new Prediction();
    p.userId = user; p.matchId = "demo"; p.innings = 1; p.overNo = 0; p.bucket = bucket;
    return p;
  }

  @Test
  void givesTenForExactAndThreeForNextBucket() {
    var balls = mock(BallRepository.class);
    var preds = mock(PredictionRepository.class);
    var users = mock(UserRepository.class);
    List<Ball> over = new ArrayList<>();
    for (int i = 0; i < 6; i++) {
      Ball b = new Ball();
      b.innings = 1; b.overNo = 0; b.legal = true; b.runs = i < 4 ? 1 : 0;
      over.add(b);
    }
    when(balls.findTopByMatchIdOrderBySeqDesc("demo")).thenReturn(Optional.of(over.get(5)));
    when(balls.findByMatchIdAndInningsOrderBySeqAsc("demo", 1)).thenReturn(over);
    when(preds.findByMatchId("demo"))
        .thenReturn(List.of(guess(1, "0-5"), guess(2, "6-10"), guess(3, "11+")));

    var board = new PredictionController(preds, balls, users, null).leaderboard("demo");

    assertEquals(List.of(10, 3, 0), board.stream().map(r -> r.get("points")).toList());
  }
}
