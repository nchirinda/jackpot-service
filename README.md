# Jackpot Service

A Spring Boot microservice that manages jackpot pool contributions and reward evaluation via Kafka.

---

## Tech Stack

- **Java 21**
- **Spring Boot 4.0.6**
- **Spring Kafka** — async bet processing via KRaft Kafka (no Zookeeper)
- **Spring Data JPA + H2** — in-memory relational database
- **Docker + Docker Compose** — fully containerised deployment

---

## Running the Application

### Option A — Fully Dockerised (recommended)

Builds and starts Kafka, Kafka UI, and the application together.

**Prerequisites:** Docker and Docker Compose installed.

```bash
docker-compose up --build
```

This will:
1. Start the Kafka broker (KRaft mode)
2. Start the Kafka UI at `http://localhost:9090`
3. Build the application image and start it at `http://localhost:8080`

> The app waits for Kafka to be healthy before starting. First build may take ~2 minutes to download dependencies.

To run in the background:

```bash
docker-compose up --build -d
```

To stop everything:

```bash
docker-compose down
```

To stop and wipe all volumes (clears Kafka data):

```bash
docker-compose down -v
```

---

### Option B — Local Development (app only)

Run only Kafka and Kafka UI in Docker, then run the application locally with Maven.

**Step 1 — Start Kafka:**

```bash
docker-compose up kafka kafka-ui -d
```

Wait for Kafka to become healthy (~30 seconds):

```bash
docker-compose ps
# kafka should show: Up (healthy)
```

**Step 2 — Start the application:**

```bash
./mvnw spring-boot:run
```

The app starts on `http://localhost:8080`.

---

## Service URLs

| Service | URL |
|---|---|
| Jackpot API | `http://localhost:8080` |
| Kafka UI | `http://localhost:9090` |
| H2 Console (local only) | `http://localhost:8080/h2-console` |

> **H2 Console JDBC URL:** `jdbc:h2:mem:jackpotdb`

---

## Running Tests

Tests use embedded Kafka and an in-memory H2 database — no external services required.

```bash
./mvnw test
```

---

## Seeded Jackpots

Two jackpots are seeded automatically on startup. Retrieve their UUIDs from the `GET /api/v1/jackpots` endpoint.

| Name | Contribution Type | Reward Type |
|---|---|---|
| Daily Fixed Jackpot | Fixed 5% of each bet | 10% flat chance |
| Mega Variable Jackpot | Starts at 10%, decays as pool grows | Starts at 2%, reaches 100% when pool hits 10,000 |

---

## API Endpoints

### Get All Jackpots

```
GET /api/v1/jackpots
```

**Response:**
```json
[
  {
    "jackpotId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
    "name": "Daily Fixed Jackpot"
  },
  {
    "jackpotId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
    "name": "Mega Variable Jackpot"
  }
]
```

---

### Get Jackpot by ID

```
GET /api/v1/jackpots/{jackpotId}
```

**Response:**
```json
{
  "jackpotId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "name": "Daily Fixed Jackpot"
}
```

**Error (not found):**
```json
{ "error": "No jackpot found with ID: 3fa85f64-5717-4562-b3fc-2c963f66afa6" }
```

---

### Publish a Bet

Publishes a bet to the `jackpot-bets` Kafka topic. The Kafka consumer picks it up asynchronously, calculates the contribution, and persists a `JackpotContribution` record.

```
POST /api/v1/bets/publish
```

**Request Body:**
```json
{
  "betId": "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11",
  "userId": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "jackpotId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "betAmount": 100.00
}
```

All IDs must be valid UUIDs. `betAmount` must be greater than `0`.

**Response `202 Accepted`:**
```
Bet ID: [a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11] processed successfully.
```

**Error `400 Bad Request` (validation failure):**
```json
{
  "betId": "Bet ID is required",
  "userId": "User ID is required"
}
```

---

### Evaluate Jackpot Reward

Evaluates whether a previously published bet wins the jackpot. The bet must have been published and consumed by Kafka first.

```
POST /api/v1/bets/evaluate-reward
```

**Request Body:**
```json
{
  "betId": "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11",
  "userId": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "jackpotId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "betAmount": 100.00
}
```

**Response `200 OK` (win):**
```json
{
  "betId": "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11",
  "userId": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "jackpotId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "won": true,
  "rewardAmount": 1005.00,
  "message": "Congratulations! You won the jackpot!"
}
```

**Response `200 OK` (no win):**
```json
{
  "betId": "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11",
  "userId": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "jackpotId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "won": false,
  "rewardAmount": 0,
  "message": "Better luck next time!"
}
```

**Error `404 Not Found`** (bet not yet consumed by Kafka):
```json
{ "error": "No contribution found for betId: a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11. Bet must be published first." }
```

---

## Contribution & Reward Strategies

### Contribution

| Type | Behaviour |
|---|---|
| `FIXED` | Flat percentage of every bet amount added to the pool |
| `VARIABLE` | Starts at a high percentage, decreases as pool grows (floored at 0.1%) |

### Reward

| Type | Behaviour |
|---|---|
| `FIXED` | Flat probability chance on every evaluation |
| `VARIABLE` | Win probability grows as pool grows; guaranteed win when pool hits the configured limit |

---

## Full Flow Example (curl)

Replace `<JACKPOT_ID>` with a UUID returned by `GET /api/v1/jackpots`.

```bash
# Step 1 — get available jackpots and note the jackpotId
curl http://localhost:8080/api/v1/jackpots

# Step 2 — publish a bet
curl -X POST http://localhost:8080/api/v1/bets/publish \
  -H "Content-Type: application/json" \
  -d '{
    "betId": "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11",
    "userId": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
    "jackpotId": "<JACKPOT_ID>",
    "betAmount": 100.00
  }'

# Step 3 — wait a moment for Kafka to consume and process the bet

# Step 4 — evaluate reward
curl -X POST http://localhost:8080/api/v1/bets/evaluate-reward \
  -H "Content-Type: application/json" \
  -d '{
    "betId": "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11",
    "userId": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
    "jackpotId": "<JACKPOT_ID>",
    "betAmount": 100.00
  }'
```

---
