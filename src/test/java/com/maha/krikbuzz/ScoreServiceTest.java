package com.maha.krikbuzz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class ScoreServiceTest {
  @Test
  void wideAddsARunButNotABall() {
    var repo = mock(BallRepository.class);
    Ball four = new Ball();
    four.innings = 1; four.runs = 4; four.legal = true;
    Ball wide = new Ball();
    wide.innings = 1; wide.extras = 1; wide.legal = false;
    when(repo.findTopByMatchIdOrderBySeqDesc("demo")).thenReturn(Optional.of(wide));
    when(repo.findByMatchIdAndInningsOrderBySeqAsc("demo", 1)).thenReturn(List.of(four, wide));

    var score = new ScoreService(repo).score("demo");

    assertEquals(5, score.get("runs"));
    assertEquals("0.1", score.get("overs"));
  }
}
