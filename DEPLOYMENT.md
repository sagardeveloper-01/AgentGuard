# AgentGuard Deployment & Operational Setup Guide

This guide details how to deploy, configure, run database migrations, execute automated security tests, and access dashboards for AgentGuard from a fresh machine.

---

## 1. Prerequisites

Before deploying AgentGuard, ensure your machine has the following tools installed:
- **Git** (v2.30+)
- **Docker Engine** (v24.0+) & **Docker Compose** (v2.20+)
- **Java JDK 21** & **Apache Maven** (v3.9+ for local builds)

---

## 2. Step-by-Step Setup Instructions for a Fresh Machine

### Step 1: Clone Repository
```bash
git clone https://github.com/enterprise/agentguard.git
cd agentguard
```

### Step 2: Configure Environment Variables
Copy `.env.example` to create your local `.env` configuration file:
```bash
cp .env.example .env
```
*(Optionally edit `.env` to update `POSTGRES_PASSWORD`, `JWT_SECRET`, or `GRAFANA_ADMIN_PASSWORD`).*

### Step 3: Launch Docker Ecosystem
Start the complete AgentGuard stack in background mode:
```bash
docker compose up -d
```
This command starts:
- PostgreSQL 16 (`agentguard-postgres`)
- Redis 7 (`agentguard-redis`)
- Apache Kafka & Zookeeper (`agentguard-kafka`)
- Prometheus (`agentguard-prometheus`)
- Grafana (`agentguard-grafana`)
- AgentGuard Backend & Dashboard (`agentguard-backend`)

### Step 4: Verify Container Health & Services
Check the health status of all containers:
```bash
docker compose ps
```
Ensure all services report `(healthy)`.

### Step 5: Execute Database Migrations (Automatic via Flyway)
Database schema migrations run automatically on container boot via Flyway. To manually verify schema migration status:
```bash
docker compose logs agentguard | grep "Flyway"
```

### Step 6: Execute Automated Test Suite (96/96 Tests)
To run the automated security, trajectory, and adversarial test suite locally:
```bash
mvn clean test
```
Or run tests inside an isolated container environment:
```bash
docker compose -f docker-compose.test.yml up --build --exit-code-from agentguard-test-runner
```

---

## 3. Accessible Endpoints & Dashboards

Once all containers are healthy, access the following URLs in your web browser:

| Component / Interface | URL | Credentials / Notes |
| :--- | :--- | :--- |
| **Security Operations Dashboard** | [http://localhost:8080/index.html](http://localhost:8080/index.html) | Single-Page Security Interface |
| **REST API Base** | [http://localhost:8080/api/v1/](http://localhost:8080/api/v1/) | Authenticated REST Endpoints |
| **Actuator Health Endpoint** | [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health) | System & Dependency Status |
| **Prometheus Metrics Stream** | [http://localhost:8080/actuator/prometheus](http://localhost:8080/actuator/prometheus) | Prometheus Micrometer Metrics |
| **Prometheus UI** | [http://localhost:9090](http://localhost:9090) | Target: `agentguard:8080` |
| **Grafana Operational Dashboards** | [http://localhost:3000](http://localhost:3000) | User: `admin` / Password: (`GRAFANA_ADMIN_PASSWORD`) |

---

## 4. Operational Maintenance & Shutdown Commands

### View Live Backend Logs
```bash
docker compose logs -f agentguard
```

### Restart Backend Service
```bash
docker compose restart agentguard
```

### Stop All Containers & Preserve Data Volumes
```bash
docker compose down
```

### Full Teardown (Including Data Volumes)
```bash
docker compose down -v
```
