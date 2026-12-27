# Architecture

## Diagram
    Browser --REST / WebSocket--> Spring Boot (Render, Docker)
                                    |--> Postgres (Neon; H2 locally)
                                    |--> Groq LLM

## Data model
- users: id, email (unique), passwordHash, name, role
- balls: id, matchId, seq, innings, overNo, ballInOver, runs, extras, extraType, wicket, legal, batter, bowler, dismissal, commentary
- predictions: id, userId, matchId, innings, overNo, bucket (unique per user, match, innings and over)
- chat_messages: id, userId, matchId, text, createdAt

## Ball flow
SimulatorService creates a ball with the next seq, saves it, then publishes an event. MatchSocketHandler sends it to every client of that match using a thread pool.

## Reconnect
The client connects with since=<seq>. It is registered first, then missed balls are replayed from the database. A per-client lock and lastSent keep balls in order without repeats.

## Auth
Passwords are hashed with BCrypt. A 24-hour JWT carries user id and role. No token gives 401; the wrong role gives 403.

## Predictions
Only the next over is open. Saving is synchronized with the simulator, and a unique constraint allows one prediction per fan per over. 10 points for the right bucket, 3 for a neighbouring one.

## AI guardrails
Java computes facts from stored balls, and the model answers or summarises using them. Numbers not found in the facts are rejected. This cannot catch a correct number attached to the wrong player. Commentary is rewritten in batches on a separate thread, and lines containing digits are rejected. Chat moderation uses a word list and the model.

## Trade-offs
- Scores are calculated from balls on each request: always consistent, but slower as traffic grows.
- AI commentary is batched to save free-tier quota, so not every ball gets an AI line.
- One instance is simple, but the rate limit and socket list live in memory.
- JWTs need no server sessions, but cannot be revoked before they expire.

## Scaling to 100,000 fans
Sending from one server would likely break first. The redis-scaling branch relays balls between two local instances with Redis pub/sub; it is not deployed. Next: shared rate limits, relayed chat and commentary, one simulator, and cached balls and scores.
