package com.maha.krikbuzz;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class HealthTest {
  @Test
  void healthReturnsOk() {
    assertEquals(Map.of("status", "ok"), new HealthController().health());
  }
}