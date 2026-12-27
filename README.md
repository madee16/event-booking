# event-booking

Event Booking microservices app (Distributed Systems final project). Clients browse events and book seats; a booking is confirmed only after `booking-service` checks over HTTP (OpenFeign) that the user exists, the event exists, and free seats remain.

## Team and services

| Service | Folder | Owner | Port | Main endpoints | Calls |
|---|---|---|---|---|---|
| user-service | `userservice` | Rahma Werdi | 8081 | `POST /api/users`, `GET /api/users`, `GET/PUT/DELETE /api/users/{id}` | — |
| event-service | `eventservice` | Mohamed Jalel Masmoudi | 8082 | `POST /api/events`, `GET /api/events`, `GET/PUT/DELETE /api/events/{id}` | — |
| booking-service | `bookingservice` | Mahdi Kammoun | 8083 | `POST /api/bookings`, `GET /api/bookings`, `GET /api/bookings/{id}` | user-service, event-service (OpenFeign) |
| api-gateway | `gatewayapi` | Rayen El Kemel | 8080 | routes `/api/users/**`, `/api/events/**`, `/api/bookings/**` | all three services |

## Architecture

```text
Client (Postman / browser / curl)
          |
          v
  api-gateway (:8080)
     /     |     \
    v      v      v
user-service  event-service  booking-service
   (:8081)       (:8082)        (:8083)
     |             |              |
  [userdb]     [eventdb]     [bookingdb]
    (H2)          (H2)           (H2)

  booking-service ---> user-service    (HTTP / OpenFeign)
  booking-service ---> event-service   (HTTP / OpenFeign)
```

Clients never call a business service directly — all traffic enters through `api-gateway` on port `8080`. Each service has its own in-memory H2 database and services never share a database. Databases reset on every restart; `user-service` and `event-service` seed demo data on startup (users 1–2, events 1–2).

## Prerequisites

- Docker Desktop running
- Java 21 or newer
- Maven wrapper (included in each service folder; internet access is needed for the first build)

## Build the jars and start with Docker

Build the four service jars before starting Docker Compose (each `Dockerfile` copies `target/*.jar`).

**Windows (PowerShell / CMD):**

```powershell
cd userservice; .\mvnw.cmd clean package -DskipTests; cd ..
cd eventservice; .\mvnw.cmd clean package -DskipTests; cd ..
cd bookingservice; .\mvnw.cmd clean package -DskipTests; cd ..
cd gatewayapi; .\mvnw.cmd clean package -DskipTests; cd ..
```

**Linux / macOS:**

```bash
(cd userservice && ./mvnw clean package -DskipTests)
(cd eventservice && ./mvnw clean package -DskipTests)
(cd bookingservice && ./mvnw clean package -DskipTests)
(cd gatewayapi && ./mvnw clean package -DskipTests)
```

Then start the full stack from the repository root:

```bash
docker compose up --build
```

Use `docker compose up --build -d` to run in detached mode. The first build and startup take a few minutes while base images and Maven dependencies are downloaded.

## Test through the gateway

Send all requests to `http://localhost:8080` only (using curl or the Postman collection in `postman/event-booking.postman_collection.json`).

Demo scenario with the seeded data:

- `GET http://localhost:8080/api/users` → `200`, 2 users (`1` = `Sara Ben Ali`)
- `GET http://localhost:8080/api/events` → `200`, 2 events (`2` = `Spring Boot Workshop`, `capacity: 5`, `remainingSeats: 5`)
- `POST http://localhost:8080/api/bookings` with `{"userId":1,"eventId":2,"seats":2}` → `201`, `{"id":1,"userId":1,"userName":"Sara Ben Ali","eventId":2,"eventTitle":"Spring Boot Workshop","seats":2}`
- `GET http://localhost:8080/api/bookings/1` → `200`
- `POST http://localhost:8080/api/bookings` with `{"userId":1,"eventId":2,"seats":4}` → `409` `Not enough seats for event 2` (only 3 free seats left)
- `POST http://localhost:8080/api/bookings` with `{"userId":999,"eventId":2,"seats":1}` → `404` `User 999 not found`
- `POST http://localhost:8080/api/bookings` with `{"userId":1,"eventId":999,"seats":1}` → `404` `Event 999 not found`
- `POST http://localhost:8080/api/bookings` with `{"userId":1,"eventId":2,"seats":0}` → `400` `Validation failed` with `errors.seats`
- Stop `event-service` with `docker compose stop event-service`, then `POST http://localhost:8080/api/bookings` with `{"userId":1,"eventId":2,"seats":1}` → `503` `Event service is not available`. Run `docker compose start event-service` to bring it back.

Error JSON format is the same in every service:

```json
{"status": ..., "message": "...", "errors": {}}
```

## Useful commands

```bash
docker compose ps
docker compose logs booking-service
docker compose stop event-service
docker compose start event-service
docker compose down
```

## Ports

Only port `8080` is published on the host machine. Ports `8081`, `8082`, and `8083` are internal to the Docker network (`http://localhost:8081/...` must not answer on your computer).

Inside the Docker network, services reach each other via:

- `http://user-service:8081`
- `http://event-service:8082`
- `http://booking-service:8083`

## Running from IntelliJ instead (optional)

Start the four Spring Boot main classes in this order:

1. `UserserviceApplication` (`8081`)
2. `EventserviceApplication` (`8082`)
3. `BookingserviceApplication` (`8083`)
4. `GatewayapiApplication` (`8080`)

Local URL defaults are `http://localhost:8081`, `http://localhost:8082`, and `http://localhost:8083`. Stop any instances running in IntelliJ before running `docker compose up`.
