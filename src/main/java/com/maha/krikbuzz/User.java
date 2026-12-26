package com.maha.krikbuzz;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @Column(unique = true, nullable = false) public String email;
  @Column(nullable = false) public String passwordHash;
  public String name;
  @Column(nullable = false) public String role;
}