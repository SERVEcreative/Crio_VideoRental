# RentVideo

RESTful backend API for an online video rental system built with **Spring Boot 3.3**, **Java 21**, **Spring Security (Stateless JWT)**, **Spring Data JPA**, and **MySQL** (with **H2** for integration tests).

## Tech Stack

- Java 21
- Spring Boot 3.3.9 (Web, Data JPA, Security, Validation)
- JWT (`io.jsonwebtoken:jjwt-*` `0.11.5`, HS256)
- MySQL (runtime) / H2 in-memory (tests)
- Maven

## Configuration

Configure via environment variables (defaults shown from `src/main/resources/application.properties`):

| Variable | Default | Description |
| --- | --- | --- |
| `PORT` | `8080` | Server port |
| `DB_URL` | `jdbc:mysql://localhost:3306/rentvideo_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | MySQL JDBC URL |
| `DB_USERNAME` | `root` | Database username |
| `DB_PASSWORD` | _(empty)_ | Database password |
| `JWT_SECRET` | _(dev default, 32+ bytes)_ | HS256 signing secret (override in production) |
| `JWT_EXPIRATION_MS` | `86400000` | Token validity in ms (24h default) |

## Running the App

```bash
mvn spring-boot:run
```

## Running Tests

Integration tests use the `test` profile with an H2 in-memory database (no MySQL required):

```bash
mvn test
```

## Authentication

- Passwords are hashed using **BCrypt**.
- `POST /api/auth/login` verifies email and password and returns a **JWT Bearer token** (`token`, `tokenType`, `expiresIn`, `user`).
- All protected endpoints require the header: `Authorization: Bearer <token>`.
- Sessions are completely stateless (`SessionCreationPolicy.STATELESS`).

> **Note:** `POST /api/auth/register` currently accepts an optional `role` (`CUSTOMER` or `ADMIN`, defaulting to `CUSTOMER`) for ease of testing. Restrict self-registration to `CUSTOMER` before deploying to production.

## Rental Rules

- Each user can hold **at most 2 active rentals** at a time. Attempting a 3rd active rental returns `409 Conflict`.
- Renting a video marks it unavailable (`availabilityStatus = false`); returning it marks it available again.
- Only the user who rented a video (or an `ADMIN`) can return it (`403 Forbidden` otherwise).

## API Endpoints

### Auth (`/api/auth`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Public | Register a new user (`201 Created`) |
| `POST` | `/api/auth/login` | Public | Authenticate and receive JWT token (`200 OK`) |
| `GET` | `/api/auth/me` | Authenticated | Get current user profile (`200 OK`) |

### Videos (`/api/videos`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/videos` | `CUSTOMER`, `ADMIN` | List available videos |
| `GET` | `/api/videos/{videoId}` | `CUSTOMER`, `ADMIN` | Get a single video by ID |
| `GET` | `/api/videos/all` | `ADMIN` | List all videos (including unavailable) |
| `POST` | `/api/videos` | `ADMIN` | Add a new video (`201 Created`) |
| `PUT` | `/api/videos/{videoId}` | `ADMIN` | Update an existing video |
| `DELETE` | `/api/videos/{videoId}` | `ADMIN` | Delete a video (`204 No Content`, `409` if rental records exist) |

### Rentals (`/api`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/videos/{videoId}/rent` | `CUSTOMER`, `ADMIN` | Rent an available video (`201 Created`, `409` if unavailable or max 2 active rentals reached) |
| `POST` | `/api/videos/{videoId}/return` | Owner or `ADMIN` | Return an active rental (`200 OK`, `403` if another customer's rental) |
| `GET` | `/api/rentals/my` | `CUSTOMER`, `ADMIN` | List the current user's rentals |
| `GET` | `/api/rentals` | `ADMIN` | List all rentals |

## Quick Examples

```bash
# 1. Register a customer (defaults to CUSTOMER) and an admin
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"secret123","firstName":"Alice","lastName":"Doe"}'

curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@example.com","password":"admin123","firstName":"Admin","lastName":"User","role":"ADMIN"}'

# 2. Login to get a JWT token
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@example.com","password":"admin123"}'

# 3. Add a video (Admin JWT)
curl -X POST http://localhost:8080/api/videos \
  -H "Authorization: Bearer <ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"title":"3 Idiots","director":"Rajkumar Hirani","genre":"Comedy-Drama"}'

# 4. List available videos (Customer JWT)
curl http://localhost:8080/api/videos \
  -H "Authorization: Bearer <CUSTOMER_TOKEN>"

# 5. Rent a video (max 2 active per user)
curl -X POST http://localhost:8080/api/videos/1/rent \
  -H "Authorization: Bearer <CUSTOMER_TOKEN>"

# 6. Return a video
curl -X POST http://localhost:8080/api/videos/1/return \
  -H "Authorization: Bearer <CUSTOMER_TOKEN>"
```
