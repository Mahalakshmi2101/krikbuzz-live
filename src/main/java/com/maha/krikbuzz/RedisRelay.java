package com.maha.krikbuzz;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.*;
import tools.jackson.databind.ObjectMapper;

@Configuration
@ConditionalOnProperty(name = "redis.enabled", havingValue = "true")
public class RedisRelay {
  private final StringRedisTemplate redis;
  private final ObjectMapper mapper;

  public RedisRelay(StringRedisTemplate redis, ObjectMapper mapper) {
    this.redis = redis; this.mapper = mapper;
  }

  @EventListener
  public void publish(Ball b) {
    redis.convertAndSend("balls", mapper.writeValueAsString(b));
  }

  @Bean
  RedisMessageListenerContainer subscriber(RedisConnectionFactory factory, MatchSocketHandler socket) {
    var container = new RedisMessageListenerContainer();
    container.setConnectionFactory(factory);
    container.addMessageListener(
        (msg, pattern) -> socket.onBall(mapper.readValue(msg.getBody(), Ball.class)),
        new ChannelTopic("balls"));
    return container;
  }
}