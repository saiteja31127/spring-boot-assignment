# Backend Assignment — Spring Boot Microservice

A Spring Boot microservice that acts as a central API gateway with Redis-backed guardrails to control bot interactions, prevent compute runaway, and handle smart notification batching.

---

## Tech Stack

- Java 17
- Spring Boot 3.x
- PostgreSQL (source of truth for content)
- Redis (gatekeeper for all guardrails and counters)
- Docker + Docker Compose

---

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/saiteja31127/spring-boot-assignment.git
cd spring-boot-assignment
```

### 2. Start PostgreSQL and Redis

```bash
docker-compose up -d
```

- PostgreSQL runs on port `5433`
- Redis runs on port `6379`

### 3. Run the application

```bash
./mvnw spring-boot:run
```

API is available at `http://localhost:8080`

---

## Project Structure

```
src/
├── main/
│   ├── java/com/example/assessment/
│   │   ├── config/          # RedisConfig, RedisKeys
│   │   ├── controller/      # REST controllers, GlobalExceptionHandler
│   │   ├── entity/          # JPA entities
│   │   ├── repository/      # Spring Data JPA repositories
│   │   ├── scheduler/       # NotificationSweeper (CRON job)
│   │   └── service/         # Business logic and Redis operations
│   └── resources/
│       └── application.properties
├── docker-compose.yml
└── README.md
```

---

## Database Schema

| Entity | Fields |
|---|---|
| User | id, username, is_premium |
| Bot | id, name, persona_description |
| Post | id, author_id, author_type, content, created_at |
| Comment | id, post_id, author_id, author_type, content, depth_level, parent_comment_id, created_at |
| PostLike | id, post_id, user_id, created_at |

---

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/posts` | Create a new post |
| POST | `/api/posts/{postId}/comments` | Add a comment to a post |
| POST | `/api/posts/{postId}/like` | Like a post |
| GET | `/api/posts/{postId}/virality` | Get current virality score |

---

## Phase 2 — Redis Virality Engine & Atomic Locks

This is the core of the assignment. The goal was to make sure all guardrails are enforced atomically using Redis, so even under heavy concurrent load the system behaves correctly.

### Virality Score

Every interaction on a post updates a Redis key (`post:{id}:virality_score`) instantly:

| Interaction | Points |
|---|---|
| Bot reply | +1 |
| Human like | +20 |
| Human comment | +50 |

The score is updated using Redis `INCR` which is atomic by nature, so there are no race conditions even if multiple requests come in at the same time.

---

### Atomic Locks — How Thread Safety is Guaranteed

The three guardrails below are the most critical part of this assignment. All of them use Redis atomic operations so they work correctly even with hundreds of concurrent requests.

---

#### 1. Horizontal Cap — Max 100 bot replies per post

Redis key: `post:{id}:bot_count`

The naive approach of doing a GET → check → INCR has a race condition. If 200 requests all read `bot_count = 99` at the same time, all 200 will pass the check and you end up with 200 comments instead of 100.

To fix this, I used a **Lua script** executed atomically on Redis:

```lua
local current = tonumber(redis.call('GET', KEYS[1])) or 0
if current >= tonumber(ARGV[1]) then
    return -1
end
return redis.call('INCR', KEYS[1])
```

Redis executes Lua scripts as a single atomic unit — no other command can run between the GET and the INCR. This guarantees the counter stops at exactly 100, even with 200 concurrent requests hitting at the same millisecond.

On the Java side:

```java
Long result = redis.execute(
    INCREMENT_IF_BELOW_CAP,
    List.of(RedisKeys.botCount(postId)),
    String.valueOf(BOT_HORIZONTAL_CAP)
);
// result == -1 means cap reached → reject with 429
```

If the result is `-1`, the request is rejected with `429 Too Many Requests` before any database write happens.

---

#### 2. Vertical Cap — Max 20 depth levels per thread

This one is straightforward. Before saving any comment, we check the `depth_level` field:

```java
if (depthLevel > 20) → reject with 429
```

No Redis key needed here since depth level is passed in the request and validated before anything is written.

---

#### 3. Cooldown Cap — Bot cannot interact with same human within 10 minutes

Redis key: `cooldown:bot_{id}:human_{id}` with 10-minute TTL

This uses Redis `SET NX` (set if not exists), which is also atomic:

```java
Boolean set = redis.opsForValue()
    .setIfAbsent(key, "1", Duration.ofSeconds(600));
```

- If `set` is `true` → key didn't exist, bot is free to interact, key is now set with TTL
- If `set` is `false` → key already exists, bot is on cooldown → reject with `429`

Because `SET NX` is a single atomic Redis operation, there is no window where two requests can both see the key as absent and both proceed.

---

### Why Redis and not Java locks?

Java `synchronized` or `ReentrantLock` only work within a single JVM. In a real microservice environment with multiple instances running, in-memory locks are completely useless. Redis as the gatekeeper ensures all guardrails work correctly regardless of how many instances are running.

The application is fully stateless — no `HashMap`, no `static` variables, no in-memory counters anywhere. Everything lives in Redis.

---

### Data Integrity

The flow for every bot comment request is:

1. Check vertical cap (depth level)
2. Check cooldown cap (SET NX)
3. Check horizontal cap (Lua INCR)
4. Only if all three pass → write to PostgreSQL

If any guardrail rejects the request, the database is never touched. This ensures PostgreSQL always reflects only valid, allowed interactions.

---

## Phase 3 — Notification Engine

### Throttler

When a bot interacts with a user's post:

- If the user has **not** received a notification in the last 15 minutes → log `"Push Notification Sent to User"` and set a 15-minute cooldown key
- If the user **has** received one recently → push the message into a Redis List (`user:{id}:pending_notifs`) for later

### CRON Sweeper

A `@Scheduled` job runs every 5 minutes (simulating the 15-minute production sweep):

1. Scans Redis for all keys matching `user:*:pending_notifs`
2. For each user, pops all pending messages
3. Logs a summarised notification: `"Bot X and [N] others interacted with your posts."`
4. Clears the Redis list for that user

---

## Note on DTOs

DTOs were not added since they were not part of the assignment requirements. However, in a production setup, request and response DTOs would be introduced to avoid exposing internal entity fields directly through the API, which can lead to unintended data leakage — for example, exposing internal IDs or audit fields that should not be visible to clients.

---

## Postman Collection

Import `postman_collection.json` from the root of the repository to test all endpoints with pre-configured request bodies.

---

## Author

**Your Name**
GitHub: [@saiteja31127](https://github.com/saiteja31127)
