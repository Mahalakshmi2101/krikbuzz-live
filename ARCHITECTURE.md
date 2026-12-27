# Architecture

    Browser -- REST --> Spring Boot --> Postgres (Neon)
    Browser <-- WebSocket -- Spring Boot --> Groq LLM

Hosted on Render with Docker. H2 is used locally.

## Ball flow
SimulatorService creates a ball with the next `seq`, saves it, then publishes an event. MatchSocketHandler sends it to every client of that match using a thread pool.

## Reconnect
The client connects with `since=<seq>`. It is registered first, then missed balls are replayed from the database. A per-client lock and `lastSent` keep balls in order without repeats.

## Auth
Passwords are hashed with BCrypt. A 24-hour JWT carries user id and role. No token gives 401; the wrong role gives 403.

## Predictions
Only the next over is open. Saving is synchronized with the simulator, and a unique constraint allows one prediction per fan per over. 10 points for the right bucket, 3 for a neighbouring one.

## AI guardrails
For questions, Java computes facts about the current innings from stored balls, and the model answers using only those facts. An answer containing a number that is not in the facts is rejected, as are predictions. This check cannot catch a correct number attached to the wrong player. Commentary is rewritten in batches on a separate thread, and lines containing digits are rejected. Chat moderation uses a word list and the model.

## Scaling to 100,000 fans (not built)
Sending from one server would break first. Next steps: several instances with Redis pub/sub, one simulator, serialise each message once, and cache recent balls and scores.
