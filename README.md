# RentVideo

RESTful backend API for an online video rental system built with **Spring Boot 3.3**, **Java 21**, **Spring Security (HTTP Basic Auth)**, **Spring Data JPA**, and **MySQL** (with **H2** for integration tests).

## Tech Stack

- Java 21
- Spring Boot 3.3.9 (Web, Data JPA, Security, Validation)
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

Protected endpoints use **HTTP Basic Auth** with the registered email and password (BCrypt-hashed in the database, stateless sessions).

> **Note:** `POST /api/auth/register` currently accepts an optional `role` (`CUSTOMER` or `ADMIN`, defaulting to `CUSTOMER`) for ease of testing. Restrict self-registration to `CUSTOMER` before deploying to production.

## API Endpoints

### Auth (`/api/auth`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Public | Register a new user (`201 Created`) |
| `POST` | `/api/auth/login` | Public | Verify credentials (`200 OK`) |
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
| `POST` | `/api/videos/{videoId}/rent` | `CUSTOMER`, `ADMIN` | Rent an available video (`201 Created`, `409` if unavailable) |
| `POST` | `/api/videos/{videoId}/return` | Owner or `ADMIN` | Return an active rental (`200 OK`, `403` if another customer's rental) |
| `GET` | `/api/rentals/my` | `CUSTOMER`, `ADMIN` | List the current user's rentals |
| `GET` | `/api/rentals` | `ADMIN` | List all rentals |

## Quick Examples

```bash
# Register a customer
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"secret123","firstName":"Alice","lastName":"Doe"}'

# Register an admin
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@example.com","password":"admin123","firstName":"Admin","lastName":"User","role":"ADMIN"}'

# Add a video (Admin)
curl -u admin@example.com:admin123 -X POST http://localhost:8080/api/videos \
  -H "Content-Type: application/json" \
  -d '{"title":"Inception","director":"Christopher Nolan","genre":"Sci-Fi"}'

# List available videos (Customer)
curl -u alice@example.com:secret123 http://localhost:8080/api/videos

# Rent a video (Customer)
curl -u alice@example.com:secret123 -X POST http://localhost:8080/api/videos/1/rent

# Return a video (Customer)
curl -u alice@example.com:secret123 -X POST http://localhost:8080/api/videos/1/return
```
