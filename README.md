# PostPilot — Agentic AI for Professional Networking

**PostPilot** is a LinkedIn‑style professional networking backend built as a **Spring Boot microservices** platform, with an **agentic AI "Content Studio"** (Spring AI) that drafts, self‑critiques, moderates, and publishes posts grounded in the user's own content via **RAG**.

> Stack: Spring Boot 4.1.0 · Spring Cloud 2025.1.2 · Java 21 · Spring AI 2.0.0 · PostgreSQL · Neo4j · pgvector · Apache Kafka · Netflix Eureka

---

## Table of contents
- [Architecture](#architecture)
- [Services](#services)
- [Tech stack](#tech-stack)
- [The Agentic Content Studio (ai-service)](#the-agentic-content-studio-ai-service)
- [Request flow & auth](#request-flow--auth)
- [Event-driven flow (Kafka)](#event-driven-flow-kafka)
- [Getting started](#getting-started)
- [API reference](#api-reference)
- [End-to-end test](#end-to-end-test)

---

## Architecture

<img width="726" height="432" alt="image" src="https://github.com/user-attachments/assets/d010345f-6d1e-4e65-bc93-73e36169cbf4" />

<img width="729" height="263" alt="Screenshot 2026-06-27 at 23 37 12" src="https://github.com/user-attachments/assets/cbe639fb-f3be-4dc6-8ce6-79af3b4f4945" />



## Services

| Service | Port | Context | Storage | Responsibility |
|---|---|---|---|---|
| **discovery-server** | 8761 | — | — | Netflix Eureka service registry |
| **api-gateway** | 8080 | — | — | Spring Cloud Gateway; routes `/api/v1/**`, validates JWT, injects `X-User-Id` |
| **user-service** | 9020 | `/users` | PostgreSQL `usersDB` | Signup/login, issues JWT |
| **posts-service** | 9010 | `/posts` | PostgreSQL `postsDB` | Create/read posts; publishes `post-created-topic` |
| **connections-service** | 9030 | `/connections` | Neo4j | Connection requests/accept/reject; first‑degree graph; publishes connection events |
| **ai-service** | 9040 | `/ai` | PostgreSQL `aiDB` + pgvector | **Agentic Content Studio**, RAG, MCP server; consumes `post-created-topic` |
| **notification-service** | 9050 | — | PostgreSQL `notificationsDB` | Consumes Kafka events, notifies users' connections |

---

## Tech stack

- **Framework:** Spring Boot 4.1.0, Spring Cloud 2025.1.2, Java 21
- **AI:** Spring AI 2.0.0 (OpenAI `gpt-4o` chat + `text-embedding-3-small`), **pgvector** vector store, **MCP** server (`spring-ai-starter-mcp-server-webmvc`)
- **Service discovery / gateway:** Netflix Eureka, Spring Cloud Gateway (WebFlux)
- **Messaging:** Apache Kafka (event‑driven, async fan‑out)
- **Persistence:** PostgreSQL (relational), Neo4j (connections graph), pgvector (embeddings)
- **Auth:** JWT (HS384), validated at the gateway

---

## The Agentic Content Studio (ai-service)

The flagship feature: an **agentic workflow** that turns a topic into a published, on‑brand, quality‑checked post.

```
generate(topic)
  ├─ Planner      → structured ContentPlan {angle, hook, keyPoints, tone}
  ├─ Writer       → drafts the post; AUTONOMOUSLY calls RAG tools
  │                 (searchMyPosts = style, searchNetworkPosts = angle)
  ├─ Critic loop  → scores 0–10; revises until ≥ 8 or MAX_ITERATIONS
  ├─ Formatter    → adds hook + hashtags
  └─ Moderation   → safety gate (structured ModerationResult)
publish(content)   ← human-confirmed, re-moderated, written via posts-service
```

**Agentic patterns used:** Prompt Chaining (orchestrated pipeline) · Evaluator‑Optimizer / Reflection (writer↔critic loop) · Tool‑augmented autonomous LLM (the writer's RAG tool calls) · Guardrails + Human‑in‑the‑loop (moderation + confirmed publish).

**RAG:** every post is embedded into pgvector — live via the `post-created-topic` Kafka consumer, and in bulk via the **backfill** endpoint. The writer retrieves the user's own posts (voice) and network posts (fresh angle) at draft time.

**MCP:** ai-service can expose its capabilities as an **MCP server** so external assistants (Claude Desktop, Cursor) can drive the platform.

---

## Request flow & auth

1. Client logs in via `POST /api/v1/users/auth/login` → receives a **JWT**.
2. Client calls any protected route with `Authorization: Bearer <jwt>`.
3. The **gateway's `AuthenticationFilter`** validates the token, extracts the user id, and forwards the request downstream with an **`X-User-Id`** header (`StripPrefix=2` removes `/api/v1`).
4. Each service reads `X-User-Id` via a `UserContextHolder` thread‑local.

> The `user-service` route has **no** auth filter (signup/login are public). `posts`, `connections`, and `ai` routes all require a valid JWT.

---

## Event-driven flow (Kafka)

Publishing a post is **synchronous** for the write, then an **asynchronous** fan‑out:

```
publish ─┬─(sync)──► moderate ► save to postsDB ► return PostDto
         └─(async via "post-created-topic")
                 ├─► ai-service        : embed post into pgvector (RAG grows)
                 └─► notification-svc   : look up author's first-degree connections (Neo4j)
                                          → create a notification per connection
```

**Topics:** `post-created-topic`, `post-liked-topic`, `send-connection-request-topic`, `accept-connection-request-topic`.

> Note: connections receive a **notification** about a new post — the post itself is not fanned out to a feed (there is no feed service).

---

## Getting started

### Prerequisites
- **Java 21+**
- **PostgreSQL** with the **pgvector** extension
- **Neo4j**
- **Apache Kafka** (broker on `localhost:9092`)
- **OpenAI API key**

### 1. Databases
```sql
-- one database per service
CREATE DATABASE "usersDB";
CREATE DATABASE "postsDB";
CREATE DATABASE "notificationsDB";
CREATE DATABASE "aiDB";

-- in aiDB, enable pgvector (required by ai-service)
\c aiDB
CREATE EXTENSION IF NOT EXISTS vector;
```
Neo4j: default `neo4j://127.0.0.1:7687`, user `neo4j`, password `password`.

### 2. Secrets
ai-service reads `OPENAI_API_KEY` from the environment (or an `ai-service/.env`, which is gitignored):
```bash
export OPENAI_API_KEY=sk-...
```

### 3. Start order
1. `discovery-server` (Eureka) — start first
2. `user-service`, `posts-service`, `connections-service`, `notification-service`, `ai-service`
3. `api-gateway`

Each service:
```bash
cd <service> && ./mvnw spring-boot:run
```

### 4. (Optional) Seed RAG
After posts exist, populate the vector store:
```bash
curl -X POST http://localhost:9040/ai/core/admin/backfill
```

---

## API reference

All routes below are via the **gateway** (`http://localhost:8080`). Add `Authorization: Bearer <jwt>` to everything except signup/login.

### Auth — user-service
| Method | Path | Body |
|---|---|---|
| POST | `/api/v1/users/auth/signup` | `{ name, email, password }` |
| POST | `/api/v1/users/auth/login` | `{ email, password }` → JWT |

### Posts — posts-service
| Method | Path | Notes |
|---|---|---|
| POST | `/api/v1/posts/core` | `{ content }` — create post |
| GET | `/api/v1/posts/core/{postId}` | get one |
| GET | `/api/v1/posts/core/users/{userId}/allPosts` | a user's posts |
| GET | `/api/v1/posts/core/all?page=&size=` | all posts (used by RAG backfill) |

### Connections — connections-service
| Method | Path | Notes |
|---|---|---|
| GET | `/api/v1/connections/core/first-degree` | current user's connections |
| POST | `/api/v1/connections/core/request/{userId}` | send request |
| POST | `/api/v1/connections/core/accept/{userId}` | accept |
| POST | `/api/v1/connections/core/reject/{userId}` | reject |

### Content Studio — ai-service
| Method | Path | Body / Notes |
|---|---|---|
| POST | `/api/v1/ai/core/content/generate` | `{ topic }` → `{ draft, plan, safe, moderationReason, trace[] }` |
| POST | `/api/v1/ai/core/content/publish` | `{ content }` → published `PostDto` |
| POST | `/api/v1/ai/core/admin/backfill` | (direct `:9040`) re‑embed all posts → `{ embedded }` |

---

## End-to-end test

"Write and publish a post about X":

```bash
# 1) login → token
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/users/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"alice@test.com","password":"pass123"}')

# 2) generate (agentic pipeline: plan → write+RAG → critic loop → format → moderate)
curl -s -X POST http://localhost:8080/api/v1/ai/core/content/generate \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"topic":"lessons from building event-driven microservices"}'

# 3) publish the draft (re-moderated, written via posts-service, fans out over Kafka)
curl -s -X POST http://localhost:8080/api/v1/ai/core/content/publish \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"content":"<paste the draft here>"}'
```

The `trace[]` in the generate response shows the agent's steps: `PLAN → WRITE → CRITIQUE(score) → FORMAT → MODERATE`.

---
