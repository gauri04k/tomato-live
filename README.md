# Tomato Live — Order Dispatch and Tracking Backend

A Spring Boot REST API for food ordering, asynchronous rider dispatch, payment verification, and live order tracking.

## Technology Stack

- Java 17
- Spring Boot
- Spring Security and JWT
- Spring Data JPA and Hibernate
- MySQL (TiDB Cloud)
- Maven
- Server-Sent Events (SSE)
- Docker
- Swagger / OpenAPI

## Features and Implementation Status

| Feature | Status |
|---|---|
| User registration and login | Tested |
| JWT authentication and role-based access | Tested |
| Order creation | Tested |
| Idempotency key support | Implemented |
| Order details API | Tested |
| Rider location updates | Implemented, testing pending |
| Nearest eligible rider selection | Implemented, testing pending |
| Time-limited rider offers | Implemented, testing pending |
| Asynchronous dispatch | Implemented |
| Rider offer acceptance | Implemented, testing pending |
| SSE live tracking | Initial event tested |
| HMAC-SHA256 payment webhook | Implemented, verification testing pending |
| Order support and delay classification | Implemented, testing pending |

## Architecture

The application follows a layered architecture:

- Controllers handle HTTP requests.
- Services contain business logic.
- Repositories handle database operations.
- MySQL stores application data.
- An asynchronous dispatch worker processes rider assignment.
- SSE provides live order tracking updates.

See [ARCHITECTURE.md](ARCHITECTURE.md) for more details and known trade-offs.

## Local Setup

### Requirements

- Java 17 or later
- MySQL
- Maven (or the included Maven wrapper)

### Steps

1. Clone the repository:

   `git clone https://github.com/gauri04k/tomato-live.git`

2. Open the project directory:

   `cd tomato-live`

3. Create a MySQL database named `tomato_live`.

4. Configure the environment variables listed in `.env.example`.

5. Run the application on Windows:

   `.\mvnw.cmd spring-boot:run`

The application uses port 8080 locally by default.

## Environment Variables

See `.env.example` for the required configuration:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`
- `WEBHOOK_SECRET`
- `EVAL_ENABLED`

Never commit real credentials, passwords, or secret keys.

## API Documentation

- Swagger UI: `/docs`
- OpenAPI specification: `/v3/api-docs`
- Health check: `/actuator/health`

### Live Deployment

https://tomato-live-515l.onrender.com

## Test Login

A sample customer account is available in the deployed test database:

- Email: `customer@test.com`
- Password: `Customer@123`
- Role: `CUSTOMER`

This is a demonstration account, not a production account. Do not use real personal credentials.

## Known Limitations

- Rider locations are stored in MySQL rather than Redis GEO or PostGIS.
- Dispatch uses an in-memory asynchronous executor rather than a durable message queue.
- Offer expiry is handled by scheduled processing.
- Tracking uses periodic database checks.
- ETA is approximate and does not include live traffic.
- Support responses use rule-based logic rather than an external LLM.
- Large-scale load simulation and dedicated concurrency testing remain to be completed.

## AI Usage Log

AI assistance was used during development for:

- Understanding Spring Boot concepts and backend architecture.
- Debugging deployment and database connection issues.
- Reviewing API behavior and authentication.
- Understanding payment webhook signature verification.
- Improving project documentation and identifying testing gaps.

The project code, implementation decisions, and final changes were reviewed and tested by the developer.

## Repository

https://github.com/gauri04k/tomato-live
