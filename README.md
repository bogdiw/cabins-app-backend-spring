# iaCabana — Spring Boot Backend

## Description
Spring Boot 3.5 rewrite of the **iaCabana** cabin rental management application,
originally built in Go.

It exposes a REST API for managing users, cabins, bookings, reviews and payments,
with JWT authentication, role-based authorization, database migrations, Swagger
documentation and email notifications.

## Related Repositories
- **Original Go backend:** https://github.com/bogdiw/cabins-app-backend
- **React frontend:** https://github.com/bogdiw/cabins-app-frontend

## Features
- REST API running on port `8080`.
- PostgreSQL 16 with Flyway migrations (5 entities, all relationships configured via JPA annotations).
- JWT-based authentication with refresh tokens.
- Role-based authorization (`USER`, `HOST`, `ADMIN`) using `@PreAuthorize`.
- Full CRUD for `users`, `cabins`, `bookings`, `reviews`, `payments`.
- Pagination and search (cabins by name/location).
- Request validation and centralized error handling with proper HTTP codes.
- Email notifications via MailTrap (welcome email on register, booking confirmation).
- Swagger UI auto-generated via springdoc-openapi.

## Entities & Relationships
- `User` → many `Cabin`, `Booking`, `Review` (**one-to-many**)
- `Cabin` → many `Booking`, `Review` (**one-to-many**)
- `Booking` ↔ `Payment` (**one-to-one**)

---

## How to Run the Application

### 1. Clone the Repository
```bash
git clone git@github.com:bogdiw/cabins-app-backend-spring.git
cd cabins-app-backend-spring
```

### 2. Configure MailTrap (optional but required for email tests)
Edit [application.properties](src/main/resources/application.properties) and set
your MailTrap sandbox credentials:
```properties
spring.mail.username=<your_mailtrap_username>
spring.mail.password=<your_mailtrap_password>
```

### 3. Start PostgreSQL
```bash
docker compose up postgres-db -d
```

### 4. Run the Backend
```bash
./gradlew bootRun
```
The application will start on `http://localhost:8080`. Flyway will apply all 5
migrations automatically on startup.

---

## Swagger
Open in browser:
- Swagger UI → [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- OpenAPI JSON → [http://localhost:8080/api-docs](http://localhost:8080/api-docs)

---

## API Endpoints

### Authentication
- `POST /api/auth/register` — register a new user (`role` can be `USER` or `HOST`)
- `POST /api/auth/login` — login, returns access + refresh tokens
- `POST /api/auth/refresh-token` — exchange refresh token for a new access token

### Users
- `GET /api/users` — list all users (**ADMIN only**)
- `GET /api/users/me` — get current authenticated user
- `GET /api/users/{username}` — get user by username
- `PUT /api/users/{username}` — update user (only self or ADMIN)
- `DELETE /api/users/{username}` — delete user (only self or ADMIN)

### Cabins
- `GET /api/cabins` — list cabins (public; supports `?query=`, `?page=`, `?size=`)
- `GET /api/cabins/{id}` — get cabin by id (public)
- `GET /api/cabins/my` — list cabins owned by current user
- `POST /api/cabins` — create cabin (**HOST or ADMIN**)
- `PUT /api/cabins/{id}` — update cabin (owner only)
- `DELETE /api/cabins/{id}` — delete cabin (owner only)

### Bookings
- `GET /api/bookings` — list current user's bookings
- `GET /api/bookings/all` — list all bookings (**ADMIN only**)
- `GET /api/bookings/{id}` — get booking by id
- `POST /api/bookings` — create a new booking
- `PUT /api/bookings/{id}` — update booking
- `DELETE /api/bookings/{id}` — cancel booking

### Reviews
- `GET /api/reviews/cabin/{cabinId}` — list reviews for a cabin (public)
- `POST /api/reviews` — create review (1 per user per cabin)
- `PUT /api/reviews/{id}` — update own review
- `DELETE /api/reviews/{id}` — delete own review

### Payments
- `POST /api/payments` — create a payment for a booking
- `GET /api/payments/{id}` — get payment by id
- `GET /api/payments/booking/{bookingId}` — get payment for a given booking
- `POST /api/payments/{id}/refund` — refund a completed payment

---

## Authentication & Authorization

### Overview
The application uses **JWT** (JSON Web Token) for authentication and
**role-based authorization** via Spring Security. Tokens are signed server-side
with a secret key and validated on every authenticated request.

### Authentication Flow
1. **User registration** — `POST /api/auth/register`. The user is stored in
   the local `users` table, password is hashed with BCrypt.
2. **User login** — `POST /api/auth/login` with `username` + `password`. Returns
   an `accessToken` (valid 24h) and `refreshToken` (valid 7d).
3. **Accessing protected routes** — include the access token in the
   `Authorization` header as `Bearer <token>`.

### How to Use JWT
**Login:**
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "alice", "password": "pass123"}'
```
Response:
```json
{
  "accessToken": "<jwt>",
  "refreshToken": "<jwt>",
  "tokenType": "Bearer",
  "username": "alice",
  "role": "HOST"
}
```

**Access a protected endpoint:**
```bash
curl -X GET http://localhost:8080/api/cabins/my \
  -H "Authorization: Bearer <jwt>"
```

---

## Database

### Migrations
Flyway applies SQL migrations from
[src/main/resources/db/migration](src/main/resources/db/migration) on startup:
- `V1__create_users.sql`
- `V2__create_cabins.sql`
- `V3__create_bookings.sql`
- `V4__create_reviews.sql`
- `V5__create_payments.sql`

### Connecting to the Database
The Docker postgres is exposed on port **5433** (not 5432, to avoid conflicts
with any host postgres). Default credentials:
- Database: `cabins_db`
- User: `cabins_user`
- Password: `cabins_password`

---

## Docker

### Using docker compose (postgres only)
```bash
docker compose up postgres-db -d
```

### Full stack (backend + postgres)
```bash
docker compose up --build
```

### Reset the database
```bash
docker compose down -v
docker compose up postgres-db -d
```
The `-v` flag removes the volume so the next startup rebuilds the schema from
scratch.

---

## Build

### Compile
```bash
./gradlew compileJava
```

### Build the JAR
```bash
./gradlew bootJar
```
The built artifact will be in `build/libs/cabins-app-spring-0.0.1-SNAPSHOT.jar`.

### Run the JAR
```bash
java -jar build/libs/cabins-app-spring-0.0.1-SNAPSHOT.jar
```
