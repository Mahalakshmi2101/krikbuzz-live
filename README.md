# Krikbuzz Live

Real-time cricket match centre built with Spring Boot.

Live: https://krikbuzz-live-lg7s.onrender.com

## Features
- AI innings summary for the last completed innings
- Offline support: previously loaded pages open without a connection
- Sign up and log in with JWT; fan and admin roles
- Simulated demo match, one ball every 2.5 seconds
- WebSocket live feed with replay after reconnect
- Scoreboard, next-over predictions, leaderboard
- Fan chat with rate limit and moderation
- AI commentary
- "Ask the match": questions about the current innings (score, batters, bowlers, dismissals, extras, target), with voice input in supported browsers
- Rotating team pairs and a result scorecard
- Mobile web page with a small batting and bowling game
- Offline support: previously loaded pages open without a connection

## Run locally
Needs Java 17. In PowerShell:

    $env:GROQ_API_KEY = "your_key"
    .\mvnw spring-boot:run

Open http://localhost:8080. Without a key, the AI features use fallbacks.

## Environment variables
DB_URL, DB_USER, DB_PASS, JWT_SECRET, ADMIN_EMAIL, ADMIN_PASSWORD, GROQ_API_KEY, LLM_MODEL

## Tests
    .\mvnw test
    node loadtest.mjs krikbuzz-live-lg7s.onrender.com

Load test with 50 clients on the live link: the latest run had 0 errors. Three runs on an earlier build also had 0 errors, with worst delivery spreads of 2983 ms, 1402 ms and 520 ms; the cause of the slower runs is not confirmed.

## Known limitations
- Not every ball gets an AI line; the rest keep a template line.
- "Ask the match" uses current-innings data only and refuses predictions. Numbers not found in that data are rejected, but the model could still attach a correct number to the wrong player.
- If the model is unavailable, "Ask the match" replies with the score only.
- Match outcomes and dismissals are randomly simulated.
- Unit tests cover health, prediction scoring, the wide-ball rule and JWT; API contract tests: node --test contract.mjs.
- The deployed app runs one instance. The `redis-scaling` branch relays balls between two instances with Redis pub/sub (tested locally; chat and commentary updates are not relayed).
- Groq's free tier limits requests; when the limit is reached, AI features use fallbacks.
## AI use
AI wrote most of the code. I set it up, ran it, deployed it and debugged it.
