# Leaderboard Platform

A production-ready, **generic, pluggable Leaderboard Platform** built with Java 21, Spring Boot 3.x, Kafka, Redis, and PostgreSQL.

This platform is **not** tied to any specific domain (Quiz, Spotify, YouTube, Gaming, etc.). It only understands four concepts:

- **`leaderboardId`** — which leaderboard (e.g., `quiz-weekly`, `spotify-global`, `fitness-steps-daily`)
- **`entityId`** — who/what is being ranked (e.g., `user-42`, `song-abc123`, `player-ninja`)
- **`operation`** — SET, INCREMENT, or DECREMENT
- **`score`** — the numeric value

---

## Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [Data Flow — End to End](#data-flow--end-to-end)
3. [Module Breakdown](#module-breakdown)
   - [leaderboard-common](#1-leaderboard-common)
   - [leaderboard-event](#2-leaderboard-event)
   - [leaderboard-write-service](#3-leaderboard-write-service)
   - [leaderboard-score-processor](#4-leaderboard-score-processor)
   - [leaderboard-read-service](#5-leaderboard-read-service)
4. [How to Plug In a New Application](#how-to-plug-in-a-new-application)
5. [Idempotency & Fault Tolerance](#idempotency--fault-tolerance)
6. [API Reference](#api-reference)
7. [WebSocket](#websocket)
8. [Database Schema](#database-schema)
9. [Redis Key Design](#redis-key-design)
10. [Running Locally](#running-locally)
11. [Technology Stack](#technology-stack)

---

## Architecture Overview

```
┌──────────────────────────────────────────────────────────────────────────┐
│                        EXTERNAL APPLICATIONS                              │
│  Spotify  │  YouTube  │  HackerRank  │  Gaming  │  Fitness  │  Quiz     │
│                                │                                          │
│                     HTTP POST (REST API)                                  │
│                                │                                          │
│                    ┌───────────▼───────────┐                              │
│                    │  Leaderboard Write    │  Port 8081                   │
│                    │  Service              │                              │
│                    │                       │                              │
│                    │  • Validate request   │                              │
│                    │  • Idempotency check  │                              │
│                    │  • Publish to Kafka   │                              │
│                    │  • Return HTTP 202    │                              │
│                    └───────────┬───────────┘                              │
│                                │                                          │
│                     Kafka Topic: leaderboard-events                       │
│                                │                                          │
│                    ┌───────────▼───────────┐                              │
│                    │  Score Processor       │  Port 8082                  │
│                    │                        │                             │
│                    │  • Consume events      │                             │
│                    │  • Update Redis        │                             │
│                    │  • Persist PostgreSQL  │                             │
│                    │  • Retry + DLT         │                             │
│                    └───┬──────────────┬─────┘                             │
│                        │              │                                    │
│                   ┌────▼────┐   ┌─────▼─────┐                             │
│                   │  Redis   │   │ PostgreSQL │                            │
│                   │ Cluster  │   │            │                            │
│                   └────┬────┘   └───────────┘                             │
│                        │                                                  │
│                    ┌───▼───────────────┐                                  │
│                    │  Leaderboard Read │  Port 8083                       │
│                    │  Service          │                                  │
│                    │                   │                                  │
│                    │  • Top K          │                                  │
│                    │  • Rank           │                                  │
│                    │  • Score          │                                  │
│                    │  • Around Me      │                                  │
│                    │  • WebSocket      │                                  │
│                    └───────────────────┘                                  │
│                                                                          │
│  REST API Clients  ◄──── HTTP GET    │    WebSocket ◄──── STOMP           │
│  (Mobile, Web, SDK)                 │     (Live dashboard)               │
└──────────────────────────────────────────────────────────────────────────┘
```

**Architecture Style:** CQRS (Command Query Responsibility Segregation) + Event-Driven

- **Write path** (Commands): REST → Kafka → Redis + PostgreSQL
- **Read path** (Queries): Redis directly → REST API + WebSocket

The write and read sides are completely decoupled. The write service has no Redis or PostgreSQL dependency. The read service has no Kafka or PostgreSQL dependency.

---

## Data Flow — End to End

### Step-by-step: A score update from a Quiz app

```
1. QUIZ APP                         2. WRITE SERVICE
   ─────────                            ─────────────
   POST /api/v1/leaderboards/           • Validates leaderboardId,
     quiz-weekly/scores                   entityId, score, updateMode
   {                                    • Checks X-Idempotency-Key header
     "leaderboardId": "quiz-weekly",      against Caffeine cache
     "entityId": "user-42",             • Generates ScoreUpdatedEvent
     "score": 150,                        with UUID eventId
     "updateMode": "INCREMENT"          • Publishes to Kafka topic
   }                                      "leaderboard-events"
                                        • Returns HTTP 202 Accepted
                                          (processing is ASYNC)

3. KAFKA                             4. SCORE PROCESSOR
   ─────                                ────────────────
   Topic: leaderboard-events           • Consumes ScoreUpdatedEvent
   Partition key: quiz-weekly          • Checks Redis idempotency set:
   Message: ScoreUpdatedEvent            "idempotency:leaderboard:
   Header: eventType=SCORE_UPDATED        quiz-weekly:event:uuid-123"
                                        • Loads leaderboard_definition
                                          from PostgreSQL (or cache)
                                        • Verifies status=ACTIVE
                                        • Executes Redis ZINCRBY:
                                          ZINCRBY leaderboard:quiz-weekly
                                          150 user-42
                                        • Upserts leaderboard_score table
                                          (leaderboard_id, entity_id,
                                           score, updated_at)
                                        • Commits Kafka offset

5. REDIS                             6. READ SERVICE
   ─────                                ────────────
   Sorted Set: leaderboard:quiz-weekly  GET /api/v1/leaderboards/
   user-42 → 150                          quiz-weekly/top?limit=10
   user-7  → 120                        → ZREVRANGE leaderboard:
   user-99 → 95                           quiz-weekly 0 9 WITHSCORES
                                        → Returns ranked JSON

7. WEBSOCKET BROADCAST
   ────────────────────
   Every 2 seconds, the read service polls Redis for the top 10.
   If the snapshot changed, it broadcasts to:
   /topic/leaderboard/quiz-weekly
   All subscribed WebSocket clients receive the update.
```

---

## Module Breakdown

### 1. leaderboard-common

**Purpose:** Shared library consumed by ALL modules AND external applications.

**Significance:** This is the **contract** between the Leaderboard Platform and every external application. It defines the DTOs, enums, validation rules, and the client SDK that external teams use to integrate.

```
leaderboard-common/
├── dto/           Request/Response DTOs (all Java records — immutable)
│   ├── ApiResponse<T>          Generic API response wrapper
│   ├── ScoreUpdateRequest      What clients send to submit a score
│   ├── CreateLeaderboardRequest What admins send to create a leaderboard
│   ├── LeaderboardEntryDto     A single ranked entry (rank + entityId + score)
│   ├── RankResponse            Rank query response
│   ├── AroundMeResponse        "Around me" query response
│   └── LeaderboardDefinitionDto Full leaderboard metadata
├── enums/         Domain enums
│   ├── RankingType   DESCENDING (higher=better) or ASCENDING (lower=better)
│   ├── UpdateMode    SET, INCREMENT, DECREMENT
│   ├── ResetPolicy   NONE, DAILY, WEEKLY, MONTHLY
│   └── LeaderboardStatus ACTIVE, PAUSED, ARCHIVED
├── validation/    Custom validation annotations
│   ├── @ValidLeaderboardId  Alphanumeric + hyphens, 3-100 chars
│   └── @ValidEntityId       Alphanumeric + hyphens/underscores, 1-100 chars
├── exception/     Shared exception classes
├── constant/      ApiConstants (paths, topic names, Redis keys, defaults)
├── util/          RedisKeyBuilder
└── client/        LeaderboardWriteClient (SDK for external apps)
```

**Key Design Decision:** `leaderboard-common` has **zero Spring Boot dependency**. It can be published as a standalone JAR and consumed by any Java application. External apps (Spotify, YouTube, etc.) only need to add this JAR and call `LeaderboardWriteClient`.

---

### 2. leaderboard-event

**Purpose:** Pure Java module defining Kafka event schemas and serialization.

**Significance:** This module is the **wire format** — the contract between the write service and the score processor. It has **zero Spring Boot dependency** and only depends on Jackson for JSON serialization.

```
leaderboard-event/
├── EventType               LEADERBOARD_CREATED, SCORE_UPDATED, LEADERBOARD_RESET
├── LeaderboardEvent        Sealed interface (Java 21 sealed types)
├── LeaderboardCreatedEvent  Fired when a new leaderboard is defined
├── ScoreUpdatedEvent        Fired when a score is submitted
└── LeaderboardResetEvent    Fired when a leaderboard is reset
```

All events are Java **records** — immutable, with Jackson `@JsonCreator` for polymorphic deserialization. The sealed interface ensures compile-time exhaustiveness checking in `switch` expressions.

---

### 3. leaderboard-write-service

**Purpose:** REST API gateway for ingesting score updates and leaderboard definitions.

**Significance:** This is the **entry point** for all write operations. It follows the principle of **"fire and forget"** — it validates, publishes to Kafka, and returns HTTP 202 immediately. It never touches Redis or PostgreSQL.

| Port | Responsibility |
|------|---------------|
| **8081** | REST API for writes |

**Endpoints:**

| Method | Path | Purpose |
|--------|------|---------|
| `POST` | `/api/v1/leaderboards` | Create a new leaderboard definition |
| `POST` | `/api/v1/leaderboards/{leaderboardId}/scores` | Submit a score update |

**Key Design Decisions:**

- **HTTP 202 Accepted** always — processing is asynchronous via Kafka
- **Idempotency** via `X-Idempotency-Key` header, backed by Caffeine in-memory cache (24h TTL)
- **No business logic** — no score calculation, no ranking, no database access
- **Constructor injection** — no `@Autowired`, no field injection
- **Hexagonal architecture** — ports (use cases) and adapters (Kafka, REST) are separated

**What it does NOT do:**
- Does NOT store scores in Redis
- Does NOT write to PostgreSQL
- Does NOT calculate rankings
- Does NOT read from any database

---

### 4. leaderboard-score-processor

**Purpose:** Kafka consumer that processes events, updates Redis sorted sets, and persists to PostgreSQL.

**Significance:** This is the **brain** of the platform. It is the ONLY service that writes to Redis and PostgreSQL. It ensures consistency between the fast cache (Redis) and the durable store (PostgreSQL).

| Port | Responsibility |
|------|---------------|
| **8082** | Actuator health checks only |

**Processing Pipeline:**

```
1. Consume from Kafka (leaderboard-events)
2. Deserialize event (ScoreUpdatedEvent / LeaderboardCreatedEvent / LeaderboardResetEvent)
3. Check idempotency (Redis SET with 24h TTL)
4. Load leaderboard_definition from PostgreSQL
5. Validate status (ACTIVE only)
6. Apply to Redis sorted set:
   • SET     → ZADD leaderboard:{id} {score} {entityId}
   • INCREMENT → ZINCRBY leaderboard:{id} {delta} {entityId}
   • DECREMENT → ZINCRBY leaderboard:{id} -{delta} {entityId}
7. Upsert leaderboard_score in PostgreSQL
8. Commit Kafka offset (manual acknowledgment)
```

**Fault Tolerance:**

| Failure | Behavior |
|---------|----------|
| Transient error | Retry up to 3 times with 2s backoff |
| All retries exhausted | Publish to Dead Letter Queue (`leaderboard-events-dlt`) |
| Duplicate event | Detected via Redis idempotency key, silently skipped |
| Inactive leaderboard | Event skipped with warning log |

**Redis Operations:**

```
leaderboard:quiz-weekly        (Sorted Set)
  ┌─────────────┬────────┐
  │  user-42    │  150   │
  │  user-7     │  120   │
  │  user-99    │   95   │
  └─────────────┴────────┘

idempotency:leaderboard:quiz-weekly:event:uuid-abc  (String, 24h TTL)
  → "1"
```

---

### 5. leaderboard-read-service

**Purpose:** Read-only REST API and WebSocket endpoint for querying leaderboard rankings.

**Significance:** This is the **face** of the platform for end users. It is strictly read-only — it never writes to Redis, PostgreSQL, or Kafka. It is horizontally scalable (you can run multiple instances behind a load balancer).

| Port | Responsibility |
|------|---------------|
| **8083** | REST API + WebSocket |

**REST Endpoints:**

| Method | Path | Redis Command | Description |
|--------|------|---------------|-------------|
| `GET` | `/api/v1/leaderboards/{id}/top?limit=10` | `ZREVRANGE ... WITHSCORES` | Top K entities |
| `GET` | `/api/v1/leaderboards/{id}/rank/{entityId}` | `ZREVRANK` | Rank of entity (1-based) |
| `GET` | `/api/v1/leaderboards/{id}/score/{entityId}` | `ZSCORE` | Score of entity |
| `GET` | `/api/v1/leaderboards/{id}/around/{entityId}?radius=5` | `ZREVRANK` + `ZREVRANGE` | Entity + neighbors |

**WebSocket:**

```
Endpoint: /ws/leaderboard
Topic:    /topic/leaderboard/{leaderboardId}

Client (JavaScript):
  const socket = new SockJS('/ws/leaderboard');
  const stomp = Stomp.over(socket);
  stomp.connect({}, () => {
    stomp.subscribe('/topic/leaderboard/quiz-weekly', (msg) => {
      console.log(JSON.parse(msg.body)); // Top 10 array
    });
  });
```

**Broadcast Mechanism:**

A scheduled task runs every 2 seconds. It polls Redis for the top 10 of each tracked leaderboard. If the snapshot differs from the previous one, it broadcasts the new list to the WebSocket topic. This ensures clients always see up-to-date rankings without polling the REST API.

---

## How to Plug In a New Application

**No code changes to the Leaderboard Platform are required.** Plugging in a new application is a 3-step process:

### Step 1: Create a leaderboard definition (one-time)

```bash
curl -X POST http://localhost:8081/api/v1/leaderboards \
  -H "Content-Type: application/json" \
  -d '{
    "leaderboardId": "spotify-global",
    "name": "Spotify Global Top Songs",
    "entityType": "SONG",
    "rankingType": "DESCENDING",
    "updateMode": "INCREMENT",
    "resetPolicy": "NONE"
  }'
```

This inserts a row into `leaderboard_definition`. The Score Processor picks up the `LeaderboardCreatedEvent` and persists it.

### Step 2: Add the SDK to your application

```xml
<!-- Maven -->
<dependency>
  <groupId>com.leaderboard</groupId>
  <artifactId>leaderboard-common</artifactId>
  <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### Step 3: Call the write API from your application

```java
// Spotify backend
LeaderboardWriteClient client = new LeaderboardWriteClient("http://leaderboard-write:8081");

// When a song is streamed
client.submitScore(
    new ScoreUpdateRequest("spotify-global", "song-abc123", 1L, UpdateMode.INCREMENT)
);
```

That's it. The song now appears on the leaderboard. Spotify's frontend can query:

```bash
curl http://localhost:8083/api/v1/leaderboards/spotify-global/top?limit=50
```

**Supported applications without any code changes:**

| Application | leaderboardId | entityType | updateMode | rankingType |
|-------------|---------------|------------|------------|-------------|
| Quiz Platform | `quiz-weekly` | USER | INCREMENT | DESCENDING |
| Spotify | `spotify-global` | SONG | INCREMENT | DESCENDING |
| YouTube | `youtube-trending` | VIDEO | INCREMENT | DESCENDING |
| HackerRank | `hackerrank-java` | USER | SET | DESCENDING |
| Fantasy Cricket | `fantasy-ipl-2026` | PLAYER | INCREMENT | DESCENDING |
| Racing Game | `racing-lap-times` | PLAYER | SET | ASCENDING |
| Fitness Steps | `fitness-steps-daily` | USER | INCREMENT | DESCENDING |
| Sales Dashboard | `sales-q4-2026` | AGENT | INCREMENT | DESCENDING |
| Golf Score | `golf-masters` | PLAYER | SET | ASCENDING |

---

## Idempotency & Fault Tolerance

### Write Service Idempotency (Caffeine Cache)

```
Client sends: X-Idempotency-Key: "client-generated-uuid"
Write Service: Checks Caffeine cache
  → If found → Returns HTTP 409 (Conflict) — duplicate
  → If not found → Stores key, publishes event, returns HTTP 202
  → Key expires after 24 hours
```

### Score Processor Idempotency (Redis)

```
Consumer receives: ScoreUpdatedEvent { eventId: "uuid-abc" }
Processor: SETNX idempotency:leaderboard:quiz-weekly:event:uuid-abc "1" EX 86400
  → If SETNX returns 0 → already processed, skip
  → If SETNX returns 1 → process normally
```

### Dead Letter Queue

```
Topic: leaderboard-events-dlt
  → Failed events after 3 retries end up here
  → Can be inspected and replayed manually
```

---

## API Reference

### Write Service (port 8081)

#### Create Leaderboard
```http
POST /api/v1/leaderboards
Content-Type: application/json

{
  "leaderboardId": "quiz-weekly",
  "name": "Weekly Quiz Leaderboard",
  "entityType": "USER",
  "rankingType": "DESCENDING",
  "updateMode": "INCREMENT",
  "resetPolicy": "NONE"
}
```

#### Submit Score
```http
POST /api/v1/leaderboards/quiz-weekly/scores
Content-Type: application/json
X-Idempotency-Key: 550e8400-e29b-41d4-a716-446655440000

{
  "leaderboardId": "quiz-weekly",
  "entityId": "user-42",
  "score": 150,
  "updateMode": "INCREMENT"
}
```

### Read Service (port 8083)

#### Get Top K
```http
GET /api/v1/leaderboards/quiz-weekly/top?limit=10
```

Response:
```json
{
  "success": true,
  "status": 200,
  "message": "OK",
  "data": [
    { "rank": 1, "entityId": "user-42", "score": 150 },
    { "rank": 2, "entityId": "user-7", "score": 120 },
    { "rank": 3, "entityId": "user-99", "score": 95 }
  ]
}
```

#### Get Rank
```http
GET /api/v1/leaderboards/quiz-weekly/rank/user-42
```

#### Get Score
```http
GET /api/v1/leaderboards/quiz-weekly/score/user-42
```

#### Get Around Me
```http
GET /api/v1/leaderboards/quiz-weekly/around/user-42?radius=5
```

---

## WebSocket

### Connection (STOMP over SockJS)

```javascript
const socket = new SockJS('http://localhost:8083/ws/leaderboard');
const stompClient = Stomp.over(socket);

stompClient.connect({}, () => {
  stompClient.subscribe('/topic/leaderboard/quiz-weekly', (message) => {
    const leaderboard = JSON.parse(message.body);
    // leaderboard is an array of { rank, entityId, score }
    updateUI(leaderboard);
  });
});
```

The broadcast happens every 2 seconds when the top 10 changes. This is a polling-based approach from the server side — the read service polls Redis and pushes to WebSocket subscribers.

---

## Database Schema

### Partitioning Strategy

The `leaderboard_score` table uses **HASH partitioning** by `leaderboard_id` with **8 partitions**. This isolates data per application (Spotify, HackerRank, Gaming, etc.) at the storage level without requiring manual partition management.

**Why HASH (not LIST):**

| Approach | Behavior | Suitability |
|----------|----------|-------------|
| **LIST** | Must manually create a partition for every new `leaderboardId` | ❌ Not suitable — leaderboards are created dynamically via API |
| **HASH (8 partitions)** | PostgreSQL computes `hashtext(leaderboard_id) % 8` and routes rows automatically | ✅ Fully automatic — new leaderboards are assigned to the right partition without any intervention |

**Query pruning:** When you query `WHERE leaderboard_id = 'spotify-global'`, PostgreSQL computes the same hash and scans only **one partition** — not the entire table.

**Scaling:** Start with 8 partitions. Increase to 16 or 32 as the table grows into millions of rows. You can `ATTACH PARTITION` new partitions online without downtime.

### Table: `leaderboard_definition`

*Not partitioned — small table (< 1000 rows).*

| Column | Type | Description |
|--------|------|-------------|
| `id` | BIGSERIAL | Auto-increment primary key |
| `leaderboard_id` | VARCHAR(100) UNIQUE | The leaderboard identifier (e.g., `quiz-weekly`) |
| `name` | VARCHAR(255) | Human-readable name |
| `entity_type` | VARCHAR(100) | What is being ranked (USER, SONG, VIDEO, PLAYER) |
| `ranking_type` | VARCHAR(20) | DESCENDING or ASCENDING |
| `update_mode` | VARCHAR(20) | SET, INCREMENT, or DECREMENT |
| `reset_policy` | VARCHAR(20) | NONE, DAILY, WEEKLY, or MONTHLY |
| `status` | VARCHAR(20) | ACTIVE, PAUSED, or ARCHIVED |
| `created_at` | TIMESTAMP | Creation timestamp |
| `updated_at` | TIMESTAMP | Last update timestamp |

### Table: `leaderboard_score`

*HASH partitioned by `leaderboard_id` into 8 partitions (`leaderboard_score_p0` through `leaderboard_score_p7`).*

| Column | Type | Description |
|--------|------|-------------|
| `leaderboard_id` | VARCHAR(100) | Partition key + composite PK part 1 |
| `entity_id` | VARCHAR(100) | Composite PK part 2 |
| `score` | BIGINT | Current score |
| `updated_at` | TIMESTAMP | Last score update timestamp |

**Primary Key:** `(leaderboard_id, entity_id)` — composite key ensuring one score per entity per leaderboard.

### Indexes

| Index Name | Columns | Purpose |
|------------|---------|---------|
| `idx_score_leaderboard_score` | `(leaderboard_id, score DESC)` | Fast ranked lookups: "top scores for leaderboard X" |
| `idx_score_updated_at` | `(leaderboard_id, updated_at DESC)` | Time-range queries: "scores updated in the last hour" |
| `idx_score_entity_id` | `(entity_id)` | Admin/debug: "find a specific entity across all leaderboards" |
| `idx_leaderboard_definition_leaderboard_id` | `(leaderboard_id)` | Fast leaderboard lookup by ID |
| `idx_leaderboard_definition_status` | `(status)` | Filter active/paused/archived leaderboards |

---

## Redis Key Design

| Key Pattern | Type | Purpose |
|-------------|------|---------|
| `leaderboard:{leaderboardId}` | Sorted Set | Score storage for ranking queries |
| `idempotency:leaderboard:{leaderboardId}:event:{eventId}` | String (24h TTL) | Event deduplication |
| `definition:leaderboard:{leaderboardId}` | Hash (future) | Cached leaderboard metadata |

**Sorted Set Example:**
```
ZADD leaderboard:quiz-weekly 150 user-42
ZADD leaderboard:quiz-weekly 120 user-7
ZADD leaderboard:quiz-weekly 95 user-99

ZREVRANGE leaderboard:quiz-weekly 0 9 WITHSCORES
→ user-42:150, user-7:120, user-99:95
```

---

## Running Locally

### Prerequisites

- Java 21
- Docker & Docker Compose
- Maven 3.9+

### 1. Start Infrastructure

```bash
docker-compose up -d
```

This starts:
- **Zookeeper** (port 2181) — Kafka dependency
- **Kafka** (port 9092) — Event streaming
- **PostgreSQL** (port 5432) — Durable score storage
- **Redis** (port 6379) — Fast ranking cache

### 2. Build All Modules

```bash
mvn clean install -DskipTests
```

### 3. Start Services (3 separate terminals)

```bash
# Terminal 1: Write Service
cd modules/leaderboard-write-service
mvn spring-boot:run

# Terminal 2: Score Processor
cd modules/leaderboard-score-processor
mvn spring-boot:run

# Terminal 3: Read Service
cd modules/leaderboard-read-service
mvn spring-boot:run
```

### 4. Verify

```bash
# Create a leaderboard
curl -X POST http://localhost:8081/api/v1/leaderboards \
  -H "Content-Type: application/json" \
  -d '{"leaderboardId":"demo","name":"Demo Leaderboard","entityType":"USER","rankingType":"DESCENDING","updateMode":"INCREMENT","resetPolicy":"NONE"}'

# Submit scores
for i in $(seq 1 5); do
  curl -X POST "http://localhost:8081/api/v1/leaderboards/demo/scores" \
    -H "Content-Type: application/json" \
    -H "X-Idempotency-Key: $(uuidgen)" \
    -d "{\"leaderboardId\":\"demo\",\"entityId\":\"user-$i\",\"score\":$((RANDOM % 1000)),\"updateMode\":\"SET\"}"
done

# Query top 5
curl http://localhost:8083/api/v1/leaderboards/demo/top?limit=5 | jq
```

### 5. Swagger UI

- Write Service: http://localhost:8081/swagger-ui.html
- Read Service: http://localhost:8083/swagger-ui.html

### 6. Health Checks

- Write Service: http://localhost:8081/actuator/health
- Score Processor: http://localhost:8082/actuator/health
- Read Service: http://localhost:8083/actuator/health

---

## Technology Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 21 |
| Framework | Spring Boot 3.3.x |
| Build | Maven (multi-module) |
| Message Broker | Apache Kafka |
| Cache | Redis 7 (Sorted Sets) |
| Database | PostgreSQL 16 |
| WebSocket | STOMP over SockJS |
| API Docs | OpenAPI 3 / Swagger |
| Monitoring | Micrometer + Actuator |
| Testing | JUnit 5, Mockito, Testcontainers |
| Containerization | Docker Compose (local dev only) |

### Architecture Patterns

| Pattern | Applied In |
|---------|-----------|
| **CQRS** | Write service vs Read service separation |
| **Event-Driven** | Kafka for async processing |
| **Hexagonal Architecture** | Port/Adapter pattern in all services |
| **DDD** | Domain models, ubiquitous language |
| **Repository Pattern** | JPA repositories, Redis repositories |
| **SOLID** | Single responsibility per service, dependency inversion |
| **Constructor Injection** | All services (no `@Autowired` fields) |
| **Immutable DTOs** | Java records throughout |

---

## License

This project is intended for demonstration and production use. You are free to use, modify, and deploy it as needed.