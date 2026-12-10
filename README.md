# Tempertime

REST API for collaborative event and workspace management, built with Java and Spring Boot.

**Live demo:** https://tempertime-web.vercel.app

**Live API:** `https://tempertime-api.onrender.com/api/v1`. It runs on a free plan, so the first request after a period of inactivity can take a couple of minutes.

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.10-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-4169E1?logo=postgresql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?logo=flyway&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?logo=jsonwebtokens&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![OpenAPI](https://img.shields.io/badge/OpenAPI-3.1.0-6BA539?logo=openapiinitiative&logoColor=white)
![Testcontainers](https://img.shields.io/badge/Testcontainers-291A3F)
![Tests](https://img.shields.io/badge/tests-553%20passing-brightgreen)
![License](https://img.shields.io/badge/License-MIT-blue)

---

## Project Overview

Users create **workspaces**, invite other people with a secure invite code, and organize **events** inside each workspace. An event is either **global** (every workspace user takes part) or **specific** (the owner plus the users the owner assigns). Every user can then see their own agenda, per workspace or across all their workspaces, by day, week or month in their own time zone.

- **Accounts:** register, log in, refresh and log out, update the profile, change the password, delete the account.
- **Workspaces:** create, update, archive, unarchive and delete; list them filtered by role and archived state.
- **Memberships:** join with an invite code, list users, remove a user, leave a workspace.
- **Invite codes:** read, enable, disable and regenerate (owner only).
- **Events:** create, update and delete (owner only); list and read the events you are assigned to.
- **Assignments:** global events reach every member automatically, including members who join later; specific events get users assigned and removed by the owner.
- **My agenda:** one endpoint lists the user's events across every workspace, filtered by `DAY`, `WEEK`, `MONTH` or `ALL`.

---

## Highlights

| Area | How it works, and where |
|---|---|
| **Refresh token rotation** | Refresh tokens are random UUIDs and only their SHA-256 hash is stored. Every refresh revokes the token it used and issues a new pair; changing the password revokes all of the user's refresh tokens (`RefreshTokenServiceImpl`, `UserServiceImpl`). |
| **Stateless JWT security** | `JwtAuthenticationFilter` validates the access token and builds the user from its claims (`sub`, `id`, `role`), with no session and no database lookup. 401/403 responses use the same JSON error body as the rest of the API. |
| **Invite codes** | 12-character codes from `SecureRandom` (`WorkspaceInviteCodeGenerator`), stored twice: a SHA-256 hash to find the workspace when someone joins (`WorkspaceInviteCodeLoader`), and an AES/GCM ciphertext so the owner can read the code again (`WorkspaceInviteCodeSecurityServiceImpl`). |
| **Workspace roles** | `OWNER` and `MEMBER`, checked in the service layer (`WorkspaceAccessService`, `WorkspaceAuthorizationService`). The owner cannot leave or be removed, a workspace must be archived before deletion, and an owner cannot delete the account while owning workspaces. |
| **Event scopes** | `GLOBAL` events are assigned to all current and future workspace users; `SPECIFIC` events to the owner who creates them plus the users the owner picks. Users only see events they are assigned to (`EventAccessService`, `EventServiceImpl`). |
| **Time zones** | Event dates are sent with an offset (`yyyy-MM-dd'T'HH:mm±HH:mm`, parsed strictly by `EventOffsetDateTimeDeserializer`) and stored in UTC. `DAY` / `WEEK` / `MONTH` ranges are computed in the client's IANA time zone (`EventPeriodResolver`). |
| **Limits** | 50 users and 100 events per workspace, events at most 12 months ahead, page size capped at 100, all configured in `application.yml`. |
| **Uniform errors** | One `ErrorCode` enum (45 codes), one `GlobalExceptionHandler`, one JSON body (`ApiError`) with field-level details for validation errors. |
| **Schema under control** | Flyway owns the schema (`V1__init_schema.sql`, 7 tables) and Hibernate only validates it (`ddl-auto: validate`). |
| **Tests** | 553 tests: controller, service, repository and end-to-end tests, with repositories and end-to-end flows running on a real PostgreSQL 18 through Testcontainers. |

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language and framework | Java 17, Spring Boot 3.5.10 (Web, Data JPA, Security, Validation) |
| Database | PostgreSQL 18, Flyway |
| Authentication | JWT (jjwt 0.13.0), BCrypt |
| Mapping | MapStruct 1.6.3, Lombok |
| API docs | springdoc-openapi 2.8.17 (OpenAPI 3.1.0, Swagger UI) |
| Testing | JUnit 5, Mockito, MockMvc, TestRestTemplate, Testcontainers |
| Build | Maven (Maven Wrapper included) |

---

## Architecture

Layered architecture (controller → service → repository) with packages organized by feature domain rather than by technical layer.

```mermaid
flowchart LR
    client["HTTP client"] --> filter["JwtAuthenticationFilter<br/>Spring Security"]
    filter --> controllers["Controllers<br/>/api/v1"]
    controllers --> services["Services<br/>business rules and workspace authorization"]
    services --> repos["Spring Data JPA repositories"]
    repos --> db[("PostgreSQL 18<br/>Flyway")]
    controllers -. exceptions .-> handler["GlobalExceptionHandler<br/>ApiError"]
```

| Domain | Responsibility |
|---|---|
| auth | Registration, login, token refresh and logout |
| users | User profile, password change and account deletion |
| workspaces | Workspaces, memberships, roles and invite codes |
| events | Events, assignments, period filtering and the cross-workspace agenda |
| security | Security configuration, JWT, refresh tokens and security error handling |
| common | Error model, validation, hashing, colors, normalization and pagination |
| config | CORS and OpenAPI configuration |

### Domain model

```mermaid
erDiagram
    USERS ||--o{ WORKSPACE_USER : "is member"
    WORKSPACES ||--o{ WORKSPACE_USER : has
    WORKSPACES ||--|| WORKSPACE_CODE : "invite code"
    WORKSPACES ||--o{ EVENTS : contains
    EVENTS ||--o{ EVENT_USER : "assigned to"
    USERS ||--o{ EVENT_USER : attends
    USERS ||--o{ REFRESH_TOKENS : owns
```

`workspace_user` holds the role (`OWNER` or `MEMBER`) and `event_user` holds the assignments of users to events.

---

## API Documentation

The API exposes 32 RESTful endpoints. Only `/api/v1/auth/**` and the API docs are public; everything else needs `Authorization: Bearer <accessToken>`.

| Group | Base path | Endpoints |
|---|---|---|
| Authentication | `/api/v1/auth` | 4 |
| Users | `/api/v1/users/me` | 5 |
| Workspaces | `/api/v1/workspaces` | 15 |
| Events | `/api/v1/workspaces/{workspaceId}/events` | 8 |
| **Total** | | **32** |

- **Full reference:** [docs/API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md): every endpoint, its validation rules, error codes, limits and examples.
- **Interactive:** Swagger UI at `http://localhost:8080/swagger-ui/index.html` and the OpenAPI spec at `http://localhost:8080/v3/api-docs` when running locally.

### Example: log in

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "john.doe@example.com", "password": "S3curePassw0rd"}'
```

```json
{
  "accessToken": "eyJhbGciOi...",
  "refreshToken": "3f1c2b7e-8d4a-4c1e-9b6f-2a1d0e9b7c34"
}
```

Every error has the same shape:

```json
{
  "code": "VALIDATION_ERROR",
  "message": "Validation failed for the request",
  "path": "/api/v1/auth/login",
  "timestamp": "2026-12-09T19:58:06.997162Z",
  "details": [{ "field": "password", "message": "Password is required" }]
}
```

---

## Getting Started

### Prerequisites

- Java 17+
- Docker (for PostgreSQL and for the tests), or a local PostgreSQL 18
- Maven is optional: the repository includes the Maven Wrapper

### 1. Clone repository

```bash
git clone https://github.com/benjamerc/tempertime-api.git
cd tempertime-api
```

### 2. Configure environment

Create `.env` from `.env.example` and fill in your values. The application reads `.env` from the project root automatically, and real environment variables (for example in Render or Docker) take precedence over it:

```bash
cp .env.example .env
set -a; source .env; set +a
```

| Variable | Description |
|---|---|
| `ALLOWED_ORIGINS` | Allowed frontend origins for CORS (comma-separated) |
| `DB_URL` | JDBC URL, e.g. `jdbc:postgresql://localhost:5432/tempertime_db` |
| `DB_USERNAME` | Database user |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET_KEY` | JWT signing key, used as raw text, at least 32 bytes |
| `JWT_EXPIRATION` | Access token expiration (ms) |
| `JWT_REFRESH_EXPIRATION` | Refresh token expiration (ms) |
| `WORKSPACE_INVITE_CODE_SECRET_KEY` | Base64-encoded AES key for invite codes |

`openssl rand -base64 32` produces a valid value for either key.

### 3. Start PostgreSQL

With Docker (password taken from your `DB_PASSWORD` environment variable):

```bash
docker run -d --name tempertime-postgres \
  -p 5432:5432 \
  -e POSTGRES_DB=tempertime_db \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD="$DB_PASSWORD" \
  -v tempertime-pgdata:/var/lib/postgresql \
  postgres:18
```

Or with a local PostgreSQL 18:

```sql
CREATE DATABASE tempertime_db;
```

### 4. Run application

```bash
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```

Flyway creates the schema on startup. The API runs on `http://localhost:8080`.

---

## Testing

Docker must be running: repository and end-to-end tests start PostgreSQL 18 with Testcontainers. No `.env` is needed; the `test` profile provides every value.

```bash
./mvnw test      # 538 unit and layered integration tests
./mvnw verify    # the same, plus 15 end-to-end tests
```

| Layer | Tools | Tests |
|---|---|---|
| Controller | `@WebMvcTest` + MockMvc | 171 |
| Service | JUnit 5 + Mockito | 199 |
| Repository | `@DataJpaTest` + Testcontainers | 92 |
| Other units | JUnit 5 (validators, loaders, utilities, date and period handling) | 76 |
| End-to-end | `@SpringBootTest` + TestRestTemplate + Testcontainers | 15 |
| **Total** | | **553** |

---

## Author

Developed by Benjamín Merchán

GitHub: https://github.com/benjamerc

---

## License

This project is licensed under the MIT License.
