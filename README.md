# Global Class Offering Booking System

Backend service for a global live-learning platform where teachers create course offerings with multiple sessions, and parents book entire offerings while avoiding schedule conflicts across timezones.

## Project Overview

The system models courses, offerings, sessions, users, and bookings.

- Teachers create offerings for a course.
- Each offering contains one or more sessions.
- Parents view available offerings in their local timezone.
- Parents book at the offering level, which locks all sessions in that offering for that parent.
- The service prevents a parent from booking another offering if any session overlaps with an already booked session.

## Tech Stack

- Java 17
- Spring Boot 3.2.5
- Spring Web
- Spring Data JPA / Hibernate
- Spring Security
- JWT authentication using `jjwt`
- PostgreSQL for local/dev/prod runtime
- H2 for tests
- Maven
- Lombok
- Springdoc OpenAPI / Swagger UI
- Docker and Docker Compose
- GitHub Actions CI

## Setup Instructions

Prerequisites:

- Java 17
- Maven 3.9+
- Docker Desktop, optional but recommended
- PostgreSQL, if running without Docker

Clone and enter the project:

```powershell
git clone <your-repository-url>
cd global-class-booking
```

Run tests:

```powershell
mvn test
```

Run locally with Docker:

```powershell
docker compose up --build
```

Run locally without Docker:

```powershell
$env:SPRING_PROFILES_ACTIVE="dev"
$env:DB_URL="jdbc:postgresql://localhost:5432/booking"
$env:DB_USERNAME="booking"
$env:DB_PASSWORD="booking"
$env:JWT_SECRET="VGhpcy1pcy1hLXN0cm9uZy1kZXZlbG9wbWVudC1qd3Qtc2VjcmV0LWtleQ=="
$env:JWT_EXPIRATION="86400000"
mvn spring-boot:run
```

The dev profile recreates the schema at startup and seeds demo users/data.

Demo users:

- Teacher: `teacher@example.com` / `password`
- Parent: `parent@example.com` / `password`

## Environment Variables

For `dev` profile:

| Variable | Required | Example |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | Yes | `dev` |
| `DB_URL` | Yes | `jdbc:postgresql://localhost:5432/booking` |
| `DB_USERNAME` | Yes | `booking` |
| `DB_PASSWORD` | Yes | `booking` |
| `JWT_SECRET` | Yes | Base64 encoded secret, at least 256 bits |
| `JWT_EXPIRATION` | Currently configured but token service uses 24h default | `86400000` |

For `prod` profile:

| Variable | Required |
| --- | --- |
| `SPRING_PROFILES_ACTIVE=prod` | Yes |
| `PROD_DB_URL` | Yes |
| `PROD_DB_USERNAME` | Yes |
| `PROD_DB_PASSWORD` | Yes |
| `JWT_SECRET` | Yes |

## API Documentation

Accepted OpenAPI documentation file:

- `docs/openapi.yaml`

Live Swagger UI when the app is running:

- `http://localhost:8080/swagger-ui/index.html`

OpenAPI JSON endpoint:

- `http://localhost:8080/v3/api-docs`

### Authentication

Register:

```http
POST /api/v1/auth/register
```

Login:

```http
POST /api/v1/auth/login
```

Authenticated requests use:

```http
Authorization: Bearer <jwt-token>
```

Roles:

- `TEACHER`: teacher APIs
- `PARENT`: parent APIs
- `ADMIN`: reserved platform administration role

### Course APIs

```http
POST /api/v1/courses
GET /api/v1/courses
```

### Teacher APIs

```http
POST /api/v1/teachers/offerings?timeZone=Asia/Kolkata
POST /api/v1/teachers/offerings/{offeringId}/sessions?timeZone=Asia/Kolkata
GET /api/v1/teachers/{teacherId}/offerings?timeZone=Asia/Kolkata
```

### Parent APIs

```http
GET /api/v1/parents/offerings?timeZone=America/New_York
POST /api/v1/parents/bookings?timeZone=America/New_York
GET /api/v1/parents/{parentId}/bookings?timeZone=America/New_York
```

### Legacy/Direct Resource APIs

The project also exposes direct resource routes:

```http
POST /api/v1/offerings
POST /api/v1/offerings/{offeringId}/sessions
GET /api/v1/offerings/teacher/{teacherId}
GET /api/v1/offerings/available
POST /api/v1/bookings
GET /api/v1/bookings/parent/{parentId}
```

## Example Requests

Create a teacher-local offering:

```json
{
  "title": "Saturday Batch",
  "teacherId": 1,
  "courseId": 1,
  "timeZone": "Asia/Kolkata",
  "sessions": [
    {
      "startDateTime": "2026-06-06T18:00:00",
      "endDateTime": "2026-06-06T19:00:00"
    }
  ]
}
```

Book an offering:

```json
{
  "parentId": 2,
  "offeringId": 1
}
```

## Database Schema Overview

`users`

- `id`
- `name`
- `email`, unique
- `password`
- `role`: `ADMIN`, `TEACHER`, `PARENT`

`courses`

- `id`
- `title`
- `description`

`offerings`

- `id`
- `title`
- `teacher_id`, foreign key to `users.id`
- `course_id`, foreign key to `courses.id`

`sessions`

- `id`
- `offering_id`, foreign key to `offerings.id`
- `start_time`, stored as UTC instant
- `end_time`, stored as UTC instant

`bookings`

- `id`
- `parent_id`, foreign key to `users.id`
- `offering_id`, foreign key to `offerings.id`
- `booking_time`, UTC instant
- Unique constraint on `(parent_id, offering_id)`

Relationships:

- One course has many offerings.
- One teacher user has many offerings.
- One offering has many sessions.
- One parent user has many bookings.
- One booking belongs to one offering.

## Assumptions

- Parents book an entire offering, not individual sessions.
- `TEACHER` users create and manage offerings.
- `PARENT` users book offerings.
- Session times are stored in UTC.
- Teacher-local input is accepted via `startDateTime`, `endDateTime`, and a timezone.
- Parent-local display is controlled by the `timeZone` query parameter.
- Offering capacity, cancellations, payments, and waitlists are out of scope.
- The dev profile is allowed to recreate the schema for easy local evaluation.

## Concurrency Handling Approach

Booking is handled inside a transaction.

When a parent books an offering, the service:

1. Acquires a pessimistic write lock on the parent user row.
2. Checks whether the parent already booked the same offering.
3. Checks whether any session in the new offering overlaps with any session in the parent's existing bookings.
4. Saves the booking.

This prevents simultaneous requests for the same parent from creating invalid overlapping bookings. A database unique constraint on `(parent_id, offering_id)` also prevents duplicate booking of the same offering.

## Timezone Handling Approach

All persisted session timestamps use `Instant`, which represents UTC timeline moments.

Teacher input supports two formats:

- UTC instants: `startTime` and `endTime`
- Local teacher date-times: `startDateTime`, `endDateTime`, and `timeZone`

Local date-times are converted to UTC before persistence. Responses include both UTC fields and local display fields:

- `startTime`
- `endTime`
- `startTimeLocal`
- `endTimeLocal`
- `displayTimeZone`

Parents pass their timezone using `?timeZone=America/New_York`, `?timeZone=Asia/Kolkata`, etc.

## Run Locally

With Docker:

```powershell
docker compose up --build
```

Without Docker:

```powershell
mvn test
mvn spring-boot:run
```

After startup:

- API base URL: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
