package com.maha.krikbuzz;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper; // Boot 4 uses Jackson 3

@Component
public class MatchSocketHandler extends TextWebSocketHandler {
  private static class Client {
    final WebSocketSession session;
    final String matchId;
    int lastSent;
    Client(WebSocketSession s, String m, int since) { session = s; matchId = m; lastSent = since; }
  }

  private final Map<String, Client> clients = new ConcurrentHashMap<>();
  private final ExecutorService pool = Executors.newFixedThreadPool(16);
  private final BallRepository repo;
  private final ObjectMapper mapper;

  public MatchSocketHandler(BallRepository repo, ObjectMapper mapper) {
    this.repo = repo; this.mapper = mapper;
  }

  @Override
  public void afterConnectionEstablished(WebSocketSession session) throws Exception {
    var q = UriComponentsBuilder.fromUri(session.getUri()).build().getQueryParams();
    String matchId = q.getFirst("matchId");
    int since;
    try { since = Integer.parseInt(q.getFirst("since") == null ? "0" : q.getFirst("since")); }
    catch (NumberFormatException e) { session.close(CloseStatus.BAD_DATA); return; }
    if (matchId == null) { session.close(CloseStatus.BAD_DATA); return; }

    Client c = new Client(session, matchId, since);
    clients.put(session.getId(), c);   // register first, so no live ball is missed
    pool.submit(() -> catchUp(c));     // then replay
  }

  @Override
  public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    clients.remove(session.getId());
  }

  @EventListener
  public void onBall(Ball b) {
    for (Client c : clients.values())
      if (c.matchId.equals(b.matchId)) pool.submit(() -> push(c, b));
  }

  private void push(Client c, Ball b) {
    synchronized (c) {
      if (b.seq <= c.lastSent) return;            // already sent
      if (b.seq == c.lastSent + 1) send(c, b);    // normal case
      else catchUp(c);                            // gap: fill it in order
    }
  }

  private void catchUp(Client c) {
    synchronized (c) {
      for (Ball b : repo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(c.matchId, c.lastSent))
        if (!send(c, b)) return;
    }
  }

  private boolean send(Client c, Ball b) {
    Map<String, Object> msg = new LinkedHashMap<>();
    msg.put("type", "ball");
    msg.put("seq", b.seq);
    msg.put("innings", b.innings);
    msg.put("over", b.overNo);
    msg.put("ball", b.ballInOver);
    msg.put("runs", b.runs);
    msg.put("extras", b.extras);
    msg.put("extraType", b.extraType);
    msg.put("wicket", b.wicket);
    msg.put("batter", b.batter);
    msg.put("bowler", b.bowler);
    try {
      c.session.sendMessage(new TextMessage(mapper.writeValueAsString(msg)));
      c.lastSent = b.seq;
      return true;
    } catch (IOException | IllegalStateException e) {
      clients.remove(c.session.getId());
      return false;
    }
  }
}