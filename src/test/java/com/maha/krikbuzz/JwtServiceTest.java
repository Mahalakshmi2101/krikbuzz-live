package com.maha.krikbuzz;

import static org.junit.jupiter.api.Assertions.*;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
  private final JwtService jwt = new JwtService("test-secret-that-is-at-least-32-characters");

  private User fan() {
    User u = new User();
    u.id = 7L; u.role = "FAN";
    return u;
  }

  @Test
  void tokenCarriesUserAndRole() {
    var claims = jwt.parse(jwt.create(fan()));
    assertEquals("7", claims.getSubject());
    assertEquals("FAN", claims.get("role", String.class));
  }

  @Test
  void rejectsTokenSignedWithAnotherSecret() {
    var other = new JwtService("another-secret-that-is-at-least-32-characters");
    String token = other.create(fan());
    assertThrows(JwtException.class, () -> jwt.parse(token));
  }
}
