package com.maha.krikbuzz;

import jakarta.persistence.*;

@Entity
@Table(name = "predictions",
    uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "matchId", "innings", "overNo"}))
public class Prediction {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public Long userId;
  public String matchId;
  public int innings;
  public int overNo;
  public String bucket;
}