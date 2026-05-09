# Order Processing System

A Spring Boot REST API for managing e-commerce orders — supports order creation, status tracking, lifecycle management, and automated background processing.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 4.0.6 |
| Database | PostgreSQL (prod) / H2 (dev) |
| ORM | Spring Data JPA / Hibernate |
| Validation | Jakarta Bean Validation |
| API Docs | SpringDoc OpenAPI 3 (Swagger UI) |
| Containerization | Docker + Docker Compose |
| Build Tool | Maven |

---

## Project Structure

```
src/main/java/com/utkarsh/order_processing_system/
├── controller/          # REST endpoints
├── dto/
│   ├── request/         # CreateOrderRequest, UpdateOrderStatusRequest, OrderItemRequest
│   └── response/        # OrderResponse, OrderItemResponse, ApiResponse
├── entity/              # Order, OrderItem, OrderStatus
├── exception/           # GlobalExceptionHandler, custom exceptions
├── repository/          # OrderRepository (JPA)
├── scheduler/           # OrderScheduler (background job)
└── service/             # OrderService interface + OrderServiceImpl
```

---

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/orders` | Create a new order |
| `GET` | `/api/orders/{orderId}` | Get order by ID |
| `GET` | `/api/orders?status=PENDING` | List all orders (optional status filter) |
| `PATCH` | `/api/orders/{orderId}/status` | Update order status |
| `PATCH` | `/api/orders/{orderId}/cancel` | Cancel a pending order |

All responses are wrapped in a standard `ApiResponse<T>` envelope:

```json
{
  "success": true,
  "message": "Order created successfully",
  "data": { ... },
  "timestamp": "2026-05-08T09:00:00Z"
}
```

---

## Order Lifecycle

```
PENDING ──► PROCESSING ──► SHIPPED ──► DELIVERED
   │
   └──► CANCELLED
```

- Only `PENDING → PROCESSING` and `PENDING → CANCELLED` transitions are allowed from `PENDING`.
- A background scheduler automatically moves all `PENDING` orders to `PROCESSING` every **5 minutes**.
- Manual cancellation is only permitted while an order is in `PENDING` status.

---

## Running Locally

### Prerequisites

- Docker & Docker Compose

### Option 1 — Full Stack via Docker Compose (Recommended)

```bash
docker compose up --build
```

This starts:
- PostgreSQL on port `5434`
- Spring Boot app on port `8080`

### Option 2 — Dev Mode (H2 In-Memory)

```bash
./mvnw spring-boot:run
```

Uses the `dev` profile with an in-memory H2 database. Sample data is seeded automatically from `data.sql`.

H2 Console: [http://localhost:8080/h2-console](http://localhost:8080/h2-console)
- JDBC URL: `jdbc:h2:mem:testdb`
- Username: `sa` / Password: *(empty)*

---

## Configuration Profiles

| Profile | Database | DDL | SQL Init |
|---|---|---|---|
| `dev` | H2 in-memory | `update` | `ALWAYS` |
| `local` | PostgreSQL `localhost:5432` | `validate` | `never` |
| `prod` | PostgreSQL via env vars | `update` | `never` |

Active profile is set in `application.yml`:

```yaml
spring:
  profiles:
    active: dev
```

### Production Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `orderservice` | Database name |
| `DB_USERNAME` | `postgres` | DB username |
| `DB_PASSWORD` | `postgres` | DB password |

---

## Scheduler Configuration

The background job interval is configurable via `application.yml`:

```yaml
app:
  orders:
    scheduler:
      initial-delay-ms: 300000   # 5 minutes before first run
      fixed-delay-ms: 300000     # 5 minutes between runs
```

---

## API Documentation

Swagger UI is available when the app is running:

[http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

---

## Sample Request

**Create Order**

```http
POST /api/orders
Content-Type: application/json

{
  "customerName": "Alice Johnson",
  "customerEmail": "alice@example.com",
  "items": [
    {
      "productName": "Mechanical Keyboard",
      "quantity": 1,
      "unitPrice": 3499.00
    },
    {
      "productName": "Gaming Mouse Pad",
      "quantity": 1,
      "unitPrice": 999.00
    }
  ]
}
```

---

## Testing

Run all tests:

```bash
./mvnw test
```

| Class | Location | Type | Tests |
|---|---|---|---|
| `OrderServiceImplTest` | `service/impl/` | Unit (Mockito, no Spring context) | 11 |
| `OrderControllerTest` | `controller/` | Web layer (`@WebMvcTest`) | 14 |

Test files must be placed under:
```
src/test/java/com/utkarsh/order_processing_system/
├── controller/
│   └── OrderControllerTest.java
└── service/impl/
    └── OrderServiceImplTest.java
```

**`OrderServiceImplTest`** covers: `createOrder`, `getOrderById` (found + not found), `getOrders` (all + filtered), `updateOrderStatus` (valid transition + invalid + not found), `cancelOrder` (PENDING + non-PENDING + not found), `processPendingOrders` (count + zero).

**`OrderControllerTest`** covers: request validation (blank name, bad email, empty items, zero quantity), happy-path responses, 404 on missing order, 409 on invalid transition and non-PENDING cancel, 400 on missing request body fields.

---

## Error Handling

| Scenario | HTTP Status |
|---|---|
| Order not found | `404 Not Found` |
| Invalid status transition | `409 Conflict` |
| Cancel non-pending order | `409 Conflict` |
| Validation failure | `400 Bad Request` |