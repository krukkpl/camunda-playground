# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Spring Boot 3.4 + Camunda 7.21 PoC for customer onboarding. No authentication/authorization - this is intentionally a minimal proof of concept.

## Build & Run

```bash
# Start MySQL dependency
docker-compose up -d

# Build
mvn clean package

# Run
mvn spring-boot:run
```

App runs on http://localhost:8080. Camunda webapps (Cockpit, Tasklist, Admin) at http://localhost:8080/camunda/app/ (admin/admin).

## Architecture

- **Embedded Camunda 7** - Camunda engine runs inside the Spring Boot app (not as a separate container). The Docker Compose only provides MySQL.
- **BPMN Process** (`src/main/resources/processes/onboarding.bpmn`) - `customer-onboarding` process: Start Event -> User Task (Review Application, candidateGroup=employees) -> Exclusive Gateway (approved==true/false) -> End Events
- **REST API** (`OnboardingController`) - Custom endpoints under `/api`:
  - `POST /api/applications` - starts a process instance with customer variables (firstName, lastName, age, email)
  - `GET /api/tasks` - lists pending review tasks with process variables
  - `GET /api/tasks/{taskId}` - single task detail
  - `POST /api/tasks/{taskId}/complete` - completes task with `{approved: true/false}`
- **Static frontend** - Two pages in `src/main/resources/static/`: `index.html` (customer form), `review.html` (employee task list with approve/reject)

## Key Config

- `application.yml` - datasource (MySQL on localhost:3306/camunda), Camunda admin user, schema auto-update
- `docker-compose.yml` - MySQL 8.0 with `camunda` database/user pre-created

## Tech Stack

- Java 21, Spring Boot 3.4.3, Camunda 7.21.0
- MySQL 8.0 (via Docker)
- Vanilla HTML/JS frontend (no framework)
