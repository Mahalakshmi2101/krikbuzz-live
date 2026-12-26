package com.maha.krikbuzz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  record SignupReq(@Email @NotBlank String email, @NotBlank @Size(min = 8) String password, @NotBlank String name) {}
  record LoginReq(@NotBlank String email, @NotBlank String password) {}

  private final UserRepository users;
  private final PasswordEncoder enc;
  private final JwtService jwt;

  public AuthController(UserRepository users, PasswordEncoder enc, JwtService jwt) {
    this.users = users; this.enc = enc; this.jwt = jwt;
  }

  private Map<String, Object> reply(User u) {
    return Map.of("token", jwt.create(u),
        "user", Map.of("id", u.id, "email", u.email, "name", u.name, "role", u.role));
  }

  @PostMapping("/signup")
  public ResponseEntity<?> signup(@Valid @RequestBody SignupReq r) {
    if (users.findByEmail(r.email()).isPresent())
      return ResponseEntity.status(409).body(Map.of("error", "email already registered"));
    User u = new User();
    u.email = r.email();
    u.name = r.name();
    u.passwordHash = enc.encode(r.password());
    u.role = "FAN";
    users.save(u);
    return ResponseEntity.ok(reply(u));
  }

  @PostMapping("/login")
  public ResponseEntity<?> login(@Valid @RequestBody LoginReq r) {
    Optional<User> found = users.findByEmail(r.email());
    if (found.isEmpty() || !enc.matches(r.password(), found.get().passwordHash))
      return ResponseEntity.status(401).body(Map.of("error", "invalid credentials"));
    return ResponseEntity.ok(reply(found.get()));
  }
}