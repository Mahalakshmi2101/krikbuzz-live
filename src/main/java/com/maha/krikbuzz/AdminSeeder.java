package com.maha.krikbuzz;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminSeeder implements CommandLineRunner {
  private final UserRepository users;
  private final PasswordEncoder enc;
  private final String email, password;

  public AdminSeeder(UserRepository users, PasswordEncoder enc,
      @Value("${admin.email}") String email, @Value("${admin.password}") String password) {
    this.users = users; this.enc = enc; this.email = email; this.password = password;
  }

  @Override
  public void run(String... args) {
    if (users.findByEmail(email).isPresent()) return;
    User u = new User();
    u.email = email; u.name = "Admin"; u.role = "ADMIN";
    u.passwordHash = enc.encode(password);
    users.save(u);
  }
}