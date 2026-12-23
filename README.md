# LLM Gateway

A **Spring Boot 4** API gateway that routes chat completion requests to multiple LLM providers (Groq, OpenAI, Anthropic) with automatic failover, rate limiting, token cost tracking, and JWT authentication. It also features a stunning real-time web dashboard for analytics.

This is a backend engineering portfolio project — built to demonstrate distributed-systems fundamentals (routing, resilience, fairness, security) applied to LLM provider calls. 

---

## 🎨 Web Dashboard
The project currently has two dashboards:
- **React + Vite Dashboard (`frontend/`)**: Modern analytics UI built with React and Recharts, with 5-second live polling, `localStorage` JWT persistence, Admin global overview + provider bar chart + API key lookup, and Developer personal usage view. Proxies `/api` to `http://localhost:8081`.
- **Legacy Static Dashboard (`src/main/resources/static/`)**: Glassmorphism HTML/CSS/JS UI with Chart.js and live chat, still served directly from Spring Boot at `http://localhost:8081/`.

---

## Architecture

```mermaid
flowchart TD
    Client(["🖥️ Web Dashboard / cURL"])
    Filter["RequestLoggingFilter & JwtAuthenticationFilter"]
    Controller["ChatController\nPOST /api/chat"]
    RateLimit{"RateLimiterService\nTokenBucket"}
    CB{"Resilience4j\nCircuitBreaker"}
    Router["FailoverRouter"]
    Primary["primaryProvider\nGroqProvider\nqwen3.8-27b"]
    Backup["backupProvider\nAnthropicProvider\nclaude-3-haiku"]
    DB[("🐘 Neon PostgreSQL")]
    EH["GlobalExceptionHandler"]

    Client -->|"HTTP POST"| Filter
    Filter --> Controller
    Controller -->|"tryConsume()"| RateLimit
    RateLimit -->|"token available"| CB
    CB --> Router
    Router -->|"primary call"| Primary
    Primary -->|"success"| Client
    Primary -->|"fails/rate-limit"| Router
    Router -->|"fallback call"| Backup
    Backup -->|"success"| Client
    
    Primary -.->|"Async save"| DB
    Backup -.->|"Async save"| DB
```

---

## Features

| Feature                        | Details                                                                                      |
| ------------------------------ | -------------------------------------------------------------------------------------------- |
| **Web Dashboards**             | React + Vite + Recharts dashboard (`frontend/`) with live polling, plus legacy static UI     |
| **Authentication (JWT)**       | Stateless JWT security guarding `/api/usage/**` (`ADMIN` and `DEVELOPER` roles)              |
| **Failover routing**           | Automatically retries backup provider when primary fails or hits rate limits                 |
| **Provider flexibility**       | Wires Groq (primary) and Anthropic (backup), with `OpenAiProvider` fallback when configured  |
| **Circuit Breaking**           | `Resilience4j` prevents cascading failures when a provider goes down                         |
| **Token-bucket rate limiting** | Per-API-key request throttling                                                               |
| **Database Persistence**       | PostgreSQL (Neon) integration via Spring Data JPA for users and request logs                 |
| **Cost Tracking**              | Async logging with per-provider/model token pricing (`ModelPricing`) and SQL aggregation     |

---

## Quick Start

### Prerequisites
- Java 17+
- Neon PostgreSQL Database (or local Postgres)

### 1. Clone & Configure
```bash
git clone https://github.com/PraveenAsad1/LLM_Gateway.git
cd LLM_Gateway
```

Create a `.env` file in the root directory:
```env
# Provider Keys
GROQ_API_KEY=gsk_your_key_here
ANTHROPIC_API_KEY=sk-ant_your_key_here

# Neon DB (Make sure you use quotes around the URL to prevent bash parsing issues!)
NEON_DB_URL="jdbc:postgresql://<your-neon-pooler-url>?sslmode=require"
NEON_DB_USER=your_user
NEON_DB_PASSWORD=your_password

# Security
JWT_SECRET=supersecret123456789012345678901234567890
```

### 2. Run the Gateway
```bash
set -a; source .env; set +a; ./mvnw spring-boot:run
```

The server starts on **http://localhost:8081**.
On first boot, it will automatically connect to your Neon database, create the necessary tables, and seed two users.

### 3. Run the React Dashboard (optional)
```bash
cd frontend && npm install && npm run dev
```

### 4. Access the Dashboards
- React Dashboard: Vite dev server URL (proxies `/api` to `http://localhost:8081`)
- Legacy Static Dashboard: **http://localhost:8081/**

Log in using the seeded demo credentials (dev/demo only — passwords reset on startup):
- **Admin**: `admin` / `admin123`
- **Teams (`DEVELOPER` role)**: `developer` / `developer123`, `marketing` / `marketing123`, `testing` / `testing123`, `other` / `other123`

---

## Configuration

Core settings in `src/main/resources/application.properties`:

```properties
# Circuit Breaker
gateway.circuitbreaker.failure-rate-threshold=50
gateway.circuitbreaker.wait-duration-in-open-state-seconds=30

# Rate limiting
gateway.ratelimit.capacity=20
gateway.ratelimit.refill-per-second=5

# Groq
gateway.groq.api-key=${GROQ_API_KEY:}
gateway.groq.model=qwen/qwen3.8-27b
```

## Tech Stack

- **Backend**: Spring Boot 4, Spring Security, Spring Data JPA
- **Database**: PostgreSQL (Neon) via HikariCP
- **Resilience**: Resilience4j (Circuit Breaker)
- **Frontend**: React 18, Vite, Recharts (`frontend/`), plus legacy Vanilla HTML/CSS + Chart.js
- **Auth**: io.jsonwebtoken (jjwt)
