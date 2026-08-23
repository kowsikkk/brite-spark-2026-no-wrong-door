# Problem 3 — No Wrong Door
**Brite Spark 2026 · Integration / Engineering**

A robust, production-grade unified resident gateway built in **Java 17 (Zero External Dependencies)** that aggregates data from slow, unreliable, and disparate source systems behind a clean, unified API.

---

## Architecture Overview

```
                               +-----------------------------------+
                               |     Client / Staff Browser        |
                               |    GET /api/residents/{id}        |
                               |    GET /api/residents?query=...   |
                               |    GET /api/health                |
                               +-----------------+-----------------+
                                                 |
                                                 v
                       +---------------------------------------------------+
                       |    UnifiedHttpServer (HttpServer on port 8080)    |
                       |    - Non-blocking routing                         |
                       |    - Clean JSON serialization                     |
                       +-------------------------+-------------------------+
                                                 |
                                                 v
                       +---------------------------------------------------+
                       |              UnifiedResidentService               |
                       |  - Parallel fetch orchestration (CompletableFut.) |
                       |  - Identity matching & confidence scoring         |
                       |  - Transparent degradation policy reporting       |
                       +--------------------+--------------------+---------+
                                            |                    |
                 +--------------------------+                    +--------------------------+
                 v                                                                          v
+------------------------------------+                                     +------------------------------------+
|       ResidentIndexAdapter         |                                     |      BenefitsRegisterAdapter       |
|  (Client for REST Service 8081)    |                                     |   (Client for XML Service 8082)    |
|  - Page boundary deduplication     |                                     |  - XML DOM / SAX Parsing           |
|  - HTTP client with timeouts       |                                     |  - Retry with Backoff & Jitter     |
|  - In-Memory Caching (TTL: 60s)    |                                     |  - Circuit Breaker (Closed/Open)   |
|  - Degradation status reporting    |                                     |  - In-Memory Caching (TTL: 60s)    |
+-----------------+------------------+                                     +-----------------+------------------+
                  |                                                                          |
                  v                                                                          v
       [REST Service: 8081]                                                       [XML Service: 8082]
       (Paginated JSON, Duplicates)                                               (Slow 0.7-2.4s, 15% 500 Failures)
```

---

## Requirements Checklist

### The Floor
- [x] **Graceful degradation**: Partial data beats an error page. If one source is unavailable or returns 500, the API returns available resident data with explicit metadata explaining what failed and why. Never a bare failure, never silently pretending the missing source had nothing to say.
- [x] **Retry-safe and idempotent**: Configurable exponential backoff retry policy with jitter for transient failures (HTTP 500, socket timeouts). All endpoints are idempotent.
- [x] **Correct handling of duplicate-across-pages**: Handles page boundary slippage in the upstream REST index by deduplicating record IDs during pagination.
- [x] **Runs from a clean clone using the README alone**: Includes one-click scripts for Windows (`.bat`) and Linux/macOS (`.sh`). Zero Maven/Gradle installations needed. Compiles with standard `javac`.

### Stretch Goals
- [x] **Identity matching across sources**: Multi-tier heuristic scoring engine (`Normalizer` & `IdentityMatcher`) with confidence scoring and explicit match reasons. Declines to merge uncertain matches ($< 70\%$).
- [x] **Caching with defensible expiry**: In-memory TTL cache (60s default) eliminating upstream latency ($1.5\text{s} \to <1\text{ms}$) and smoothing out transient 500s. Response headers & metadata report cache status.
- [x] **Circuit breaking**: Dedicated `CircuitBreaker` tracking upstream failure thresholds (3 consecutive failures $\to$ `OPEN`), preventing thread exhaustion and fast-failing during severe outages.

---

## Quickstart Guide

### Prerequisites
- **Java 17+** (`javac` and `java` in PATH)
- **Python 3.x** (`python3` or `py`) for running the mock services

---

### Step 1: Start the Mock Services

**On Windows:**
```cmd
scripts\run_services.bat
```
*(Or separately: `py services/rest_service.py --port 8081` and `py services/xml_service.py --port 8082`)*

**On Linux / macOS:**
```bash
chmod +x ./services/run_both.sh ./scripts/*.sh
./services/run_both.sh
```

---

### Step 2: Build & Run the Gateway

**On Windows:**
```cmd
scripts\build.bat
scripts\run.bat
```

**On Linux / macOS:**
```bash
./scripts/build.sh
./scripts/run.sh
```

The gateway will start on **`http://127.0.0.1:8080`**.

---

### Step 3: Run the Automated Test Suite

**On Windows:**
```cmd
scripts\test.bat
```

**On Linux / macOS:**
```bash
./scripts/test.sh
```

---

## API Documentation

### 1. Get Single Unified Resident View
`GET /api/residents/{id}`

Example:
```bash
curl -s http://127.0.0.1:8080/api/residents/R-10001
```

Sample Response (Healthy):
```json
{
  "resident": {
    "id": "R-10001",
    "first_name": "Ashley",
    "last_name": "Kessler",
    "date_of_birth": "1983-01-23",
    "address_line": "203 Hazel St",
    "city": "Calder Central",
    "phone": "555-346-7907",
    "program_status": "Active",
    "last_contact": "2025-04-18"
  },
  "benefits": [
    {
      "ref": "CA/2016/4001",
      "benefit_code": "HSP-A",
      "review_due": "2026-06-19",
      "source_registered_name": "KESSLER, Ashley",
      "source_registered_dob": "1983-01-23",
      "source_registered_address": "203 Hazel Street, Calder Central",
      "match_metadata": {
        "confidence_score": 1.0,
        "confidence_tier": "EXACT",
        "tier_description": "Exact match across demographic keys (Name, DOB, Address, Town)",
        "match_reasons": [
          "Exact Date of Birth match (1983-01-23)",
          "Exact Normalized Name match ('ashley kessler')",
          "Exact Normalized Address match ('203 hazel street')",
          "Matching Municipality/Town ('calder central')"
        ]
      }
    }
  ],
  "system_status": {
    "unified_view_complete": true,
    "degraded": false,
    "sources": {
      "resident_index": {
        "source_name": "resident_index",
        "status": "UP",
        "latency_ms": 2,
        "cached": true,
        "circuit_breaker_state": "N/A",
        "attempts": 1
      },
      "benefits_register": {
        "source_name": "benefits_register",
        "status": "UP",
        "latency_ms": 0,
        "cached": true,
        "circuit_breaker_state": "CLOSED",
        "attempts": 1
      }
    }
  }
}
```

Sample Response (Degraded - Benefits Down / 500):
```json
{
  "resident": {
    "id": "R-10001",
    "first_name": "Ashley",
    "last_name": "Kessler",
    "date_of_birth": "1983-01-23",
    "address_line": "203 Hazel St",
    "city": "Calder Central",
    "phone": "555-346-7907",
    "program_status": "Active",
    "last_contact": "2025-04-18"
  },
  "benefits": [],
  "system_status": {
    "unified_view_complete": false,
    "degraded": true,
    "degradation_summary": "Benefits Register service unavailable (HTTP 500: Register temporarily unavailable. Retry. (attempts: 3)); resident profile returned without benefit records.",
    "sources": {
      "resident_index": {
        "source_name": "resident_index",
        "status": "UP",
        "latency_ms": 3,
        "cached": true,
        "circuit_breaker_state": "N/A",
        "attempts": 1
      },
      "benefits_register": {
        "source_name": "benefits_register",
        "status": "DEGRADED",
        "error": "HTTP 500: Register temporarily unavailable. Retry. (attempts: 3)",
        "latency_ms": 2100,
        "cached": false,
        "circuit_breaker_state": "CLOSED",
        "attempts": 3
      }
    }
  }
}
```

---

### 2. Search Unified Residents (with Deduplication)
`GET /api/residents?query={query}&page={page}&page_size={page_size}`

```bash
curl -s "http://127.0.0.1:8080/api/residents?query=Delgado&page=1&page_size=5"
```

---

### 3. Gateway & Upstream Health Check
`GET /api/health`

```bash
curl -s http://127.0.0.1:8080/api/health
```

---

### 4. Circuit Breaker Status & Admin
- **Inspect Status**: `GET /api/circuit-breaker`
- **Manual Reset**: `POST /api/circuit-breaker`

---

## Directory Structure

```
├── DECISIONS.md                   # Detailed degradation, caching & matching policies
├── AI-USAGE.md                    # Record of AI assistance & design methodology
├── README.md                      # Quickstart and API reference
├── services/                      # Upstream mock services (REST & XML)
│   ├── rest_service.py
│   ├── xml_service.py
│   └── run_both.sh
├── src/nowrongdoor/
│   ├── Main.java                  # Application entry point
│   ├── config/AppConfig.java      # Configuration & environment loader
│   ├── model/                     # Domain records & DTOs
│   ├── matching/                  # Heuristic normalization & matching engine
│   ├── resilience/                # CircuitBreaker, ExpiringCache, RetryPolicy
│   ├── adapter/                   # Isolated upstream REST & XML adapters
│   ├── service/                   # Parallel aggregation & business logic
│   ├── server/                    # HTTP Server & Handlers
│   └── json/                      # Zero-dependency JSON parser & serializer
├── test/nowrongdoor/test/         # Automated unit & integration test suites
│   ├── TestRunner.java
│   ├── NormalizerTest.java
│   ├── IdentityMatcherTest.java
│   ├── DeduplicationTest.java
│   ├── CircuitBreakerTest.java
│   ├── ExpiringCacheTest.java
│   ├── JsonParserTest.java
│   ├── DegradationPolicyTest.java
│   └── IntegrationTest.java
└── scripts/                       # Cross-platform build, run, and test scripts
    ├── build.bat / build.sh
    ├── run.bat / run.sh
    ├── test.bat / test.sh
    └── run_services.bat
```
