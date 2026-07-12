# Ksheera Backend (Spring Boot 3 · Java 17)

Core API: auth, catalog, cart-less checkout, orders (state machine), Razorpay
payments, subscriptions, promotions, notifications (FCM + WhatsApp), and live
delivery tracking over SSE.

## Run natively

```bash
cd backend
# Postgres + Redis must be running (see root docker-compose for just infra):
#   docker compose up postgres redis
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ksheera
export JWT_SECRET=$(openssl rand -base64 48)
export RAZORPAY_KEY_ID=rzp_test_xxx RAZORPAY_KEY_SECRET=xxx
./mvnw spring-boot:run       # or: mvn spring-boot:run
# API at http://localhost:8080/api
```

On first boot a **DataSeeder** creates demo users, a product catalog, and a
`WELCOME10` promo (see the frontend README for demo logins).

> Dev uses Hibernate `ddl-auto=update`. For production set `JPA_DDL_AUTO=validate`
> and `FLYWAY_ENABLED=true`, then add migrations under `src/main/resources/db/migration`.

## API surface (selected)

| Method | Path | Auth | Purpose |
|--------|------|------|---------|
| POST | `/auth/register`, `/auth/login`, `/auth/refresh` | public | Auth |
| GET | `/catalog/products` | public | Storefront |
| GET | `/farm` | public | Farm location |
| POST | `/orders` | customer | Place order |
| GET | `/orders`, `/orders/{id}` | customer | List / view |
| GET | `/orders/{id}/track` | public (SSE) | Live status + GPS stream |
| POST | `/orders/{id}/cancel` | customer | Cancel |
| POST | `/payments/razorpay/order/{orderId}` | customer | Create Razorpay order |
| POST | `/payments/razorpay/verify` | customer | Verify signature |
| POST | `/payments/webhook` | public (HMAC) | Razorpay webhook |
| POST | `/subscriptions` | customer | Recurring delivery |
| POST | `/notifications/device-token` | customer | Register FCM token |
| GET | `/notifications`, `/notifications/unread-count` | customer | Inbox |
| POST | `/delivery/orders/{id}/location` | agent | Push GPS |
| * | `/admin/**` | admin | Product/order/promo management |

## Architecture notes

- **Order state machine** in [`OrderStatus`](src/main/java/com/ksheera/order/OrderStatus.java);
  every transition publishes an `OrderStatusChangedEvent`.
- **Event-driven notifications**: `OrderNotificationListener` (push + WhatsApp) and
  `OrderTrackingService` (SSE) both react `AFTER_COMMIT`.
- **Payments** decoupled: order is created first, Razorpay order created on demand,
  confirmed via signature verify *and* idempotent webhook.
- **Graceful degradation**: FCM/WhatsApp/AI all no-op with clear logs when unconfigured,
  so the app boots with zero external credentials.
