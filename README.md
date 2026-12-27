# Tomato Live - Order Dispatch and Tracking Backend

Spring Boot REST API for food ordering, rider dispatch, payment webhooks, and live tracking.

## Technology
- Java 17
- Spring Boot
- Spring Security and JWT
- Spring Data JPA and Hibernate
- MySQL
- Maven
- Server-Sent Events (SSE)

## Features
- User registration and login
- Role-based authentication
- Order creation and status management
- Idempotency key support
- Rider location updates
- Nearest eligible rider selection
- Time-limited rider offers
- Asynchronous dispatch
- Live order tracking using SSE
- HMAC-SHA256 payment webhook verification
- Order support and delay classification

## Run Locally
Requirements: Java 17+ and MySQL.
Create a database named tomato_live.
Configure DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET, WEBHOOK_SECRET, and EVAL_ENABLED as environment variables.
Run with: .\\mvnw.cmd spring-boot:run

## API Documentation
Swagger UI: /docs
Health check: /actuator/health

## Repository
https://github.com/gauri04k/tomato-live
