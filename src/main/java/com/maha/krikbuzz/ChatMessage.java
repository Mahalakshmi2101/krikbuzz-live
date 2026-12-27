package com.maha.krikbuzz;

import jakarta.persistence.*;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public Long userId;
  public String matchId;
  @Column(length = 300) public String text;
  public long createdAt;
}