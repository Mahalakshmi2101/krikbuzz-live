package com.maha.krikbuzz;

import jakarta.persistence.*;

@Entity
@Table(name = "balls")
public class Ball {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public String matchId;
  public int seq, innings, overNo, ballInOver, runs, extras;
  public String extraType;
  public boolean wicket, legal;
  public String batter, bowler, commentary;
  public String dismissal;
}