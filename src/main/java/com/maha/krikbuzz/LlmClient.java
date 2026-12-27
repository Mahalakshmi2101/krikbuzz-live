package com.maha.krikbuzz;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class LlmClient {
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
  private final ObjectMapper mapper;
  private final String key, model;

  public LlmClient(ObjectMapper mapper, @Value("${llm.key}") String key, @Value("${llm.model}") String model) {
    this.mapper = mapper; this.key = key; this.model = model;
  }

  public String ask(String system, String user) throws Exception {
    var body = mapper.writeValueAsString(Map.of("model", model, "reasoning_effort", "low",
        "messages", List.of(Map.of("role", "system", "content", system),
                            Map.of("role", "user", "content", user))));
    var req = HttpRequest.newBuilder(URI.create("https://api.groq.com/openai/v1/chat/completions"))
        .header("Authorization", "Bearer " + key)
        .header("Content-Type", "application/json")
        .timeout(Duration.ofSeconds(5))
        .POST(HttpRequest.BodyPublishers.ofString(body)).build();
    var res = http.send(req, HttpResponse.BodyHandlers.ofString());
    if (res.statusCode() != 200) throw new IllegalStateException("LLM " + res.statusCode());
    return mapper.readTree(res.body()).path("choices").path(0).path("message").path("content").asString("");
  }
}