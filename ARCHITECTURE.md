
# Tomato Live — System Architecture

## 1. Architecture Overview

Tomato Live is a Spring Boot REST API for food ordering, rider dispatch, payment verification, and live order tracking.

The application follows a layered architecture with controllers, services, repositories, and MySQL persistence.

## 2. Architecture Diagram

```mermaid
flowchart TD
    C[Customer] --> API[Spring Boot REST API]
    R[Restaurant] --> API
    D[Rider] --> API

    API --> AUTH[Authentication and JWT]
    API --> ORDER[Order Module]
    API --> PAY[Payment Webhook Module]
    API --> SUPPORT[Support Module]

    ORDER --> DB[(MySQL / TiDB)]
    PAY --> DB
    SUPPORT --> DB

    ORDER --> DISPATCH[Async Dispatch Worker]
    DISPATCH --> RIDER[Eligible Rider Selection]
    RIDER --> DB

    DB --> TRACK[SSE Tracking Endpoint]
    TRACK --> C
```

## 3. Main Modules

### Authentication
- User registration and login.
- JWT token generation and validation.
- Role-based access for customers, restaurants, riders, and administrators.

### Order Management
- Creates and retrieves orders.
- Supports idempotency keys during order creation.
- Manages order status transitions.

### Rider Management
- Accepts rider location updates.
- Stores rider location information in MySQL.
- Tracks rider availability and capacity.

### Dispatch
- Processes dispatch asynchronously.
- Finds eligible riders based on availability, capacity, and location.
- Creates time-limited rider offers.
- Supports offer acceptance, expiry, and retry.

### Payments
- Verifies webhook signatures using HMAC-SHA256.
- Checks payment event details and order amount.
- Prevents duplicate payment event processing.

### Live Tracking
- Uses Server-Sent Events (SSE).
- Sends order updates to connected customers.
- Uses periodic database checks for tracking updates.

### Customer Support
- Provides order-related support endpoints.
- Uses order information and rule-based delay classification.

## 4. Data Model

The following is a conceptual view of the main application entities.

```mermaid
erDiagram
    USER ||--o{ FOOD_ORDER : places
    RESTAURANT ||--o{ FOOD_ORDER : receives
    FOOD_ORDER ||--o{ RIDER_OFFER : has
    RIDER ||--o{ RIDER_OFFER : receives
    RIDER ||--o{ RIDER_LOCATION : reports
    FOOD_ORDER ||--o{ PAYMENT : has

    USER {
        long id
        string name
        string email
        string role
    }

    RESTAURANT {
        long id
    }

    RIDER {
        long id
        int capacity
    }

    FOOD_ORDER {
        long id
        long customer_id
        long restaurant_id
        long rider_id
        string status
        decimal total
    }

    RIDER_OFFER {
        long id
        long rider_id
        long order_id
        string status
        datetime expires_at
    }

    RIDER_LOCATION {
        long id
        long rider_id
    }

    PAYMENT {
        long id
        long order_id
        decimal amount
        string status
        string webhook_event_id
    }
```

This diagram describes the conceptual relationships between the application's main entities. It is not intended to represent every database column.

## 5. Dispatch Flow

1. Customer creates an order.
2. Payment is verified through the payment webhook.
3. Restaurant updates the order to the ready state.
4. Dispatch processing searches for eligible riders.
5. The system creates a time-limited rider offer.
6. A rider accepts the offer.
7. The order is assigned to the accepting rider.
8. Customers receive tracking updates through SSE.

## 6. Security

- JWT-based authentication.
- Role-based endpoint authorization.
- Password hashing using BCrypt.
- HMAC-SHA256 payment webhook verification.
- Duplicate payment event protection.

## 7. Technology and Design Trade-offs

| Area | Current implementation | Trade-off |
|---|---|---|
| Database | MySQL / TiDB | Persistent relational storage |
| Rider locations | MySQL | Simpler setup, less efficient for large-scale geo searches |
| Dispatch processing | In-memory async executor | Simple deployment, no durable queue recovery |
| Offer expiry | Scheduled processing | Simple retry mechanism |
| Tracking | SSE with periodic database checks | Simple real-time updates, not a dedicated streaming infrastructure |
| ETA | Approximate calculation | Does not account for live traffic |
| Support | Rule-based logic | No external LLM integration |

## 8. Future Improvements

- Introduce Redis GEO for efficient nearby rider searches.
- Use a durable message queue for dispatch processing.
- Add stronger concurrency and race-condition testing.
- Improve ETA using route and traffic information.
- Add large-scale load simulation.
- Improve monitoring, logging, and production reliability.
