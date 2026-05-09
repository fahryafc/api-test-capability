# API Test Capability

Small two-service Spring Boot backend system that demonstrates API design, authentication, Redis-backed sessions, RabbitMQ request/reply messaging, and database ownership boundaries.

The business context is an inquiry payment advice workflow:

- **Service A** is the client-facing API gateway.
- **Service B** owns authentication, sessions, users, inquiry payment advice records, Redis, and PostgreSQL.
- Services communicate only through RabbitMQ.

## Requirement Checklist

| Requirement | Status | Implementation |
| --- | --- | --- |
| API design and service structure | Done | Service A exposes HTTP APIs; Service B owns auth and business processing |
| Authentication flow | Done | Login request goes from Service A to Service B through RabbitMQ |
| Redis usage for authentication/session/token storage | Done | Service B stores `auth:session:<token>` with TTL and failed login counters |
| RabbitMQ usage for event-driven communication | Done | `capability.requests` and `capability.responses` topic exchanges |
| Message queue handling between services | Done | Durable request queues, durable response queue, and `correlationId` request tracking |
| Database integration from only one service | Done | Only Service B connects to PostgreSQL with Spring Data JPA |
| Error handling, validation, and clear documentation | Done | Bean validation, structured errors, documented API and message contracts |

## Stack

- Java 21
- Spring Boot 3.4
- Spring Web
- Spring AMQP
- Spring Data Redis
- Spring Data JPA
- PostgreSQL
- RabbitMQ
- Redis
- Docker Compose
- Postman collection

## Service Boundaries

| Component | Responsibility | External dependencies |
| --- | --- | --- |
| Service A | HTTP API, request validation, RabbitMQ request/reply client | RabbitMQ only |
| Service B | RabbitMQ consumers, authentication, session storage, payment advice persistence | RabbitMQ, Redis, PostgreSQL |
| RabbitMQ | Service-to-service message transport | None |
| Redis | Service B auth/session/token storage | None |
| PostgreSQL | Service B owned user and payment advice data | None |

Service A does not connect to Redis or PostgreSQL. Service A does not call Service B over HTTP, gRPC, WebSocket, or any other direct service-to-service protocol.

## Run Locally

Start everything:

```bash
docker compose up --build
```

Service A will be available at:

```text
http://localhost:8080
```

By default, PostgreSQL, Redis, and RabbitMQ are only exposed inside the Docker network. This avoids conflicts with existing local database, Redis, or RabbitMQ processes.

RabbitMQ management UI is available if you start Compose with the optional local ports override:

```bash
docker compose -f docker-compose.yml -f docker-compose.local-ports.yml up --build
```

Then open:

```text
http://localhost:15672
username: guest
password: guest
```

Stop everything:

```bash
docker compose down
```

Remove database volume if you want a clean PostgreSQL state:

```bash
docker compose down -v
```

## Demo Credentials

Service B seeds this user at startup:

```text
email: alice@example.com
password: password123
```

## API Endpoints

### Health

```http
GET /health
```

Response:

```json
{
  "status": "ok",
  "service": "service-a"
}
```

### Login

```http
POST /auth/login
Content-Type: application/json
```

Request:

```json
{
  "email": "alice@example.com",
  "password": "password123"
}
```

Success response:

```json
{
  "token": "a-random-session-token",
  "expiresAt": "2026-05-09T14:30:00Z",
  "user": {
    "id": 1,
    "email": "alice@example.com",
    "name": "Alice Demo"
  }
}
```

Invalid credentials response:

```json
{
  "error": {
    "code": "INVALID_CREDENTIALS",
    "message": "email or password is incorrect"
  }
}
```

### Create Payment Advice

```http
POST /payment-advice
Content-Type: application/json
Authorization: Bearer <token-from-login>
```

Request:

```json
{
  "inquiryId": "INQ-2026-0001",
  "amount": 250000.00,
  "currency": "IDR",
  "paymentMethod": "virtual_account"
}
```

Success response:

```json
{
  "id": 1,
  "inquiryId": "INQ-2026-0001",
  "amount": 250000.00,
  "currency": "IDR",
  "paymentMethod": "VIRTUAL_ACCOUNT",
  "paymentStatus": "ADVISED",
  "adviceMessage": "Payment advice generated for inquiry INQ-2026-0001 using VIRTUAL_ACCOUNT",
  "createdAt": "2026-05-09T14:01:00Z"
}
```

Invalid or expired token response:

```json
{
  "error": {
    "code": "UNAUTHORIZED",
    "message": "token is invalid or expired"
  }
}
```

Validation error response:

```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "inquiryId, amount, currency, and paymentMethod are required; amount must be at least 0.01"
  }
}
```

## Example cURL Flow

Login:

```bash
curl -s http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"alice@example.com","password":"password123"}'
```

Create payment advice:

```bash
curl -s http://localhost:8080/payment-advice \
  -H 'Content-Type: application/json' \
  -H "Authorization: Bearer <token-from-login>" \
  -d '{"inquiryId":"INQ-2026-0001","amount":250000.00,"currency":"IDR","paymentMethod":"virtual_account"}'
```

## RabbitMQ Communication

The services use a request/reply pattern with durable queues and correlation IDs.

### Exchanges

| Name | Type | Purpose |
| --- | --- | --- |
| `capability.requests` | topic | Service A publishes login and payment advice requests |
| `capability.responses` | topic | Service B publishes results back to Service A |

### Queues and Routing Keys

| Queue | Exchange | Routing key | Consumer |
| --- | --- | --- | --- |
| `service-b.auth.login.requests` | `capability.requests` | `auth.login.request` | Service B |
| `service-b.payment-advice.requests` | `capability.requests` | `payments.advice.request` | Service B |
| `service-a.responses` | `capability.responses` | `service-a.response` | Service A |

Service A generates a `correlationId` for each request, stores an in-memory waiter for that request, publishes the message to RabbitMQ, and waits for a response on `service-a.responses`. Service B copies the same `correlationId` into the response message.

## Event Contracts

### Login Request

Message name:

```text
auth.login.request
```

Exchange and routing:

```text
exchange: capability.requests
routing key: auth.login.request
queue: service-b.auth.login.requests
```

Payload:

```json
{
  "eventType": "auth.login.request",
  "correlationId": "26b3f37e22c14f0f90e67ce69f43f964",
  "payload": {
    "email": "alice@example.com",
    "password": "password123"
  }
}
```

### Login Result

Message name:

```text
auth.login.result
```

Exchange and routing:

```text
exchange: capability.responses
routing key: service-a.response
queue: service-a.responses
```

Success:

```json
{
  "eventType": "auth.login.result",
  "correlationId": "26b3f37e22c14f0f90e67ce69f43f964",
  "success": true,
  "payload": {
    "token": "a-random-session-token",
    "expiresAt": "2026-05-09T14:30:00Z",
    "user": {
      "id": 1,
      "email": "alice@example.com",
      "name": "Alice Demo"
    }
  }
}
```

Error:

```json
{
  "eventType": "auth.login.result",
  "correlationId": "26b3f37e22c14f0f90e67ce69f43f964",
  "success": false,
  "error": {
    "code": "INVALID_CREDENTIALS",
    "message": "email or password is incorrect"
  }
}
```

### Payment Advice Request

Message name:

```text
payments.advice.request
```

Exchange and routing:

```text
exchange: capability.requests
routing key: payments.advice.request
queue: service-b.payment-advice.requests
```

Payload:

```json
{
  "eventType": "payments.advice.request",
  "correlationId": "66e0a20fdc0643f4a6ee4dfbd74f87ac",
  "payload": {
    "token": "token-from-login",
    "inquiryId": "INQ-2026-0001",
    "amount": 250000.00,
    "currency": "IDR",
    "paymentMethod": "VIRTUAL_ACCOUNT"
  }
}
```

### Payment Advice Result

Message name:

```text
payments.advice.result
```

Exchange and routing:

```text
exchange: capability.responses
routing key: service-a.response
queue: service-a.responses
```

Success:

```json
{
  "eventType": "payments.advice.result",
  "correlationId": "66e0a20fdc0643f4a6ee4dfbd74f87ac",
  "success": true,
  "payload": {
    "id": 1,
    "inquiryId": "INQ-2026-0001",
    "amount": 250000.00,
    "currency": "IDR",
    "paymentMethod": "VIRTUAL_ACCOUNT",
    "paymentStatus": "ADVISED",
    "adviceMessage": "Payment advice generated for inquiry INQ-2026-0001 using VIRTUAL_ACCOUNT",
    "createdAt": "2026-05-09T14:01:00Z"
  }
}
```

Error:

```json
{
  "eventType": "payments.advice.result",
  "correlationId": "66e0a20fdc0643f4a6ee4dfbd74f87ac",
  "success": false,
  "error": {
    "code": "UNAUTHORIZED",
    "message": "token is invalid or expired"
  }
}
```

## Authentication and Redis Usage

Authentication is fully handled by Service B.

1. Client sends credentials to Service A through `POST /auth/login`.
2. Service A publishes `auth.login.request` to RabbitMQ.
3. Service B consumes the message.
4. Service B validates the user email and bcrypt password hash from PostgreSQL.
5. Service B creates a random session token.
6. Service B stores the session in Redis at key `auth:session:<token>` with TTL from `SESSION_TTL`.
7. Service B publishes `auth.login.result`.
8. Service A returns the result to the client.

Service B also stores failed login counters in Redis at:

```text
auth:login_attempts:<email>
```

Those counters expire after 15 minutes and demonstrate temporary auth-related state.

## Database

Only Service B connects to PostgreSQL.

Service B uses Spring Data JPA with Hibernate `ddl-auto=update` to create these tables:

```sql
create table if not exists users (
  id bigserial primary key,
  email varchar(255) not null unique,
  name varchar(255) not null,
  password_hash varchar(255) not null,
  created_at timestamptz not null
);

create table if not exists payment_advices (
  id bigserial primary key,
  user_id bigint not null,
  inquiry_id varchar(255) not null,
  amount numeric(19, 2) not null,
  currency varchar(3) not null,
  payment_method varchar(255) not null,
  payment_status varchar(255) not null,
  advice_message varchar(500) not null,
  created_at timestamptz not null
);
```

## Environment Variables

### Service A

| Variable | Default | Description |
| --- | --- | --- |
| `PORT` | `8080` | HTTP port |
| `RABBITMQ_HOST` | `localhost` | RabbitMQ host |
| `RABBITMQ_PORT` | `5672` | RabbitMQ port |
| `RABBITMQ_USERNAME` | `guest` | RabbitMQ username |
| `RABBITMQ_PASSWORD` | `guest` | RabbitMQ password |
| `REQUEST_TIMEOUT` | `8s` | Duration to wait for RabbitMQ replies |

### Service B

| Variable | Default | Description |
| --- | --- | --- |
| `RABBITMQ_HOST` | `localhost` | RabbitMQ host |
| `RABBITMQ_PORT` | `5672` | RabbitMQ port |
| `RABBITMQ_USERNAME` | `guest` | RabbitMQ username |
| `RABBITMQ_PASSWORD` | `guest` | RabbitMQ password |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/capability` | PostgreSQL JDBC URL |
| `DATABASE_USERNAME` | `capability` | PostgreSQL username |
| `DATABASE_PASSWORD` | `capability` | PostgreSQL password |
| `SESSION_TTL` | `30m` | Redis session TTL |

## Failure Cases

| Case | Where handled | Result |
| --- | --- | --- |
| Invalid JSON | Service A | `400 INVALID_JSON` |
| Missing login fields | Service A and Service B | `400 VALIDATION_ERROR` |
| Invalid credentials | Service B | `401 INVALID_CREDENTIALS` |
| Missing bearer token | Service A | `401 UNAUTHORIZED` |
| Invalid or expired token | Service B via Redis lookup | `401 UNAUTHORIZED` |
| Invalid payment advice body | Service A and Service B | `400 VALIDATION_ERROR` |
| RabbitMQ timeout | Service A | `504 SERVICE_UNAVAILABLE` |
| Database or Redis error | Service B | `500 SERVICE_ERROR` |

## Local Development Without Docker Services

Local Maven is optional for Docker Compose, but required if you want to run the Spring Boot apps directly from your host.

Start infrastructure only with host ports:

```bash
docker compose -f docker-compose.yml -f docker-compose.local-ports.yml up rabbitmq redis postgres
```

Run Service B:

```bash
cd service-b
mvn spring-boot:run
```

Run Service A:

```bash
cd service-a
mvn spring-boot:run
```

## Postman Collection

A Postman collection is included at:

```text
postman/api-test-capability.postman_collection.json
```

Import it in Postman:

1. Open Postman.
2. Click `Import`.
3. Select `postman/api-test-capability.postman_collection.json`.
4. Make sure the collection variable `base_url` is `http://localhost:8080`.
5. Run `POST /auth/login - success` first. Its test script stores the returned token into the `auth_token` collection variable.
6. Run `POST /payment-advice - create advice` after login.

Included requests:

| Folder | Request | Purpose |
| --- | --- | --- |
| Health | `GET /health` | Verify Service A is running |
| Authentication | `POST /auth/login - success` | Login through RabbitMQ and store Redis-backed token |
| Authentication | `POST /auth/login - invalid credentials` | Verify invalid credential handling |
| Payment Advice | `POST /payment-advice - create advice` | Authenticated inquiry payment advice flow through RabbitMQ |
| Payment Advice | `POST /payment-advice - invalid token` | Verify Redis token validation failure |
| Payment Advice | `POST /payment-advice - validation error` | Verify request validation failure |

## Submission Branch

The prompt asks for a branch named:

```text
developers/<your-name>
```

Create it before pushing:

```bash
git checkout -b developers/<your-name>
git push -u origin developers/<your-name>
```
